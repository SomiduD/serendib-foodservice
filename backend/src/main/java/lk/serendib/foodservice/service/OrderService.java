package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.InventoryBatch;
import lk.serendib.foodservice.domain.Order;
import lk.serendib.foodservice.domain.OrderBatchAllocation;
import lk.serendib.foodservice.domain.OrderItem;
import lk.serendib.foodservice.domain.OrderStatus;
import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.dto.OrderDto;
import lk.serendib.foodservice.dto.PlaceOrderItemRequest;
import lk.serendib.foodservice.dto.PlaceOrderRequest;
import lk.serendib.foodservice.exception.ResourceNotFoundException;
import lk.serendib.foodservice.repository.InventoryBatchRepository;
import lk.serendib.foodservice.repository.OrderRepository;
import lk.serendib.foodservice.repository.UserAccountRepository;
import lk.serendib.foodservice.security.UserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class OrderService {

    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private final OrderRepository orderRepository;
    private final InventoryBatchRepository batchRepository;
    private final UserAccountRepository userAccountRepository;
    private final WarehouseService warehouseService;
    private final ProductService productService;
    private final FefoBatchAllocator fefoAllocator;
    private final Clock clock;

    public OrderService(OrderRepository orderRepository,
                        InventoryBatchRepository batchRepository,
                        UserAccountRepository userAccountRepository,
                        WarehouseService warehouseService,
                        ProductService productService,
                        FefoBatchAllocator fefoAllocator,
                        Clock clock) {
        this.orderRepository = orderRepository;
        this.batchRepository = batchRepository;
        this.userAccountRepository = userAccountRepository;
        this.warehouseService = warehouseService;
        this.productService = productService;
        this.fefoAllocator = fefoAllocator;
        this.clock = clock;
    }

    /**
     * Places a B2B restaurant order with:
     * 1. Deterministic productId lock ordering (TreeMap) to prevent deadlocks.
     * 2. PostgreSQL SELECT ... FOR UPDATE row locks on inventory_batches to prevent overselling.
     * 3. FEFO (earliest-expiring batch first) stock allocation and traceability.
     */
    @Transactional
    public OrderDto placeOrder(PlaceOrderRequest request, UserPrincipal principal) {
        if (principal.getRole() != Role.RESTAURANT) {
            throw new AccessDeniedException("Only restaurant accounts can place orders.");
        }

        UserAccount restaurantUser = userAccountRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + principal.getId()));
        Warehouse warehouse = warehouseService.findWarehouseEntity(request.warehouseId());

        // Merge duplicate product lines and sort by productId ASC for deadlock-free lock acquisition
        Map<Long, Integer> sortedProductQuantities = new TreeMap<>();
        for (PlaceOrderItemRequest itemReq : request.items()) {
            sortedProductQuantities.merge(itemReq.productId(), itemReq.quantity(), Integer::sum);
        }

        Instant now = clock.instant();
        LocalDate today = LocalDate.now(clock);
        Order order = new Order(
                generateOrderNumber(today),
                restaurantUser,
                warehouse,
                request.deliveryNotes(),
                now
        );

        for (Map.Entry<Long, Integer> entry : sortedProductQuantities.entrySet()) {
            Long productId = entry.getKey();
            int requestedQty = entry.getValue();

            Product product = productService.findProductEntity(productId);
            List<InventoryBatch> lockedBatches = batchRepository.findSellableBatchesForUpdate(
                    warehouse.getId(), productId, today);

            List<FefoBatchAllocator.AllocationResult> allocations = fefoAllocator.allocate(
                    warehouse, product, lockedBatches, requestedQty, today);

            OrderItem orderItem = new OrderItem(product, requestedQty);
            for (FefoBatchAllocator.AllocationResult alloc : allocations) {
                orderItem.addAllocation(alloc.batch(), alloc.allocatedQuantity());
            }
            order.addItem(orderItem);
        }

        Order saved = orderRepository.save(order);
        return OrderDto.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listOrders(UserPrincipal principal, Long warehouseId, OrderStatus status) {
        Long effectiveRestaurantUserId = null;
        Long effectiveWarehouseId = warehouseId;

        if (principal.getRole() == Role.RESTAURANT) {
            effectiveRestaurantUserId = principal.getId();
        } else if (principal.getRole() == Role.WAREHOUSE_STAFF && principal.getAssignedWarehouseId() != null) {
            effectiveWarehouseId = principal.getAssignedWarehouseId();
        }

        return orderRepository.findFilteredOrders(effectiveRestaurantUserId, effectiveWarehouseId, status).stream()
                .map(OrderDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(Long orderId, UserPrincipal principal) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        enforceViewAccess(order, principal);
        return OrderDto.from(order);
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, OrderStatus targetStatus, UserPrincipal principal) {
        Order order = orderRepository.findByIdWithDetails(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        enforceStatusTransitionPermission(order, targetStatus, principal);

        order.transitionTo(targetStatus, clock.instant());

        if (targetStatus == OrderStatus.CANCELLED) {
            restoreAllocatedStock(order);
        }

        return OrderDto.from(order);
    }

    private void restoreAllocatedStock(Order order) {
        List<Long> batchIds = order.getItems().stream()
                .flatMap(item -> item.getBatchAllocations().stream())
                .map(alloc -> alloc.getInventoryBatch().getId())
                .distinct()
                .sorted()
                .toList();

        if (batchIds.isEmpty()) {
            return;
        }

        // Lock batches in deterministic id ASC order before restoring stock
        batchRepository.findAllByIdInForUpdate(batchIds);

        for (OrderItem item : order.getItems()) {
            for (OrderBatchAllocation allocation : item.getBatchAllocations()) {
                allocation.getInventoryBatch().addQuantity(allocation.getQuantityAllocated());
            }
        }
    }

    private void enforceViewAccess(Order order, UserPrincipal principal) {
        switch (principal.getRole()) {
            case ADMIN -> { /* full visibility */ }
            case RESTAURANT -> {
                if (!order.getRestaurantUser().getId().equals(principal.getId())) {
                    throw new AccessDeniedException("You can only view your own restaurant's orders.");
                }
            }
            case WAREHOUSE_STAFF -> {
                if (principal.getAssignedWarehouseId() != null
                        && !order.getWarehouse().getId().equals(principal.getAssignedWarehouseId())) {
                    throw new AccessDeniedException("You can only access orders for your assigned warehouse.");
                }
            }
        }
    }

    private void enforceStatusTransitionPermission(Order order, OrderStatus targetStatus, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }

        if (principal.getRole() == Role.RESTAURANT) {
            if (!order.getRestaurantUser().getId().equals(principal.getId())) {
                throw new AccessDeniedException("You can only manage your own restaurant's orders.");
            }
            if (targetStatus != OrderStatus.CANCELLED || order.getStatus() != OrderStatus.PLACED) {
                throw new AccessDeniedException("Restaurants can only cancel orders while in PLACED status.");
            }
            return;
        }

        // WAREHOUSE_STAFF
        if (principal.getAssignedWarehouseId() != null
                && !order.getWarehouse().getId().equals(principal.getAssignedWarehouseId())) {
            throw new AccessDeniedException("You can only fulfill orders assigned to your warehouse.");
        }
    }

    private String generateOrderNumber(LocalDate today) {
        String shortHex = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "SRD-" + ORDER_DATE_FMT.format(today) + "-" + shortHex;
    }
}
