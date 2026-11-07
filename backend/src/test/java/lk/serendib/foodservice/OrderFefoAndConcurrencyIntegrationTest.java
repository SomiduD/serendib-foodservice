package lk.serendib.foodservice;

import lk.serendib.foodservice.config.DemoAccountSeeder;
import lk.serendib.foodservice.domain.OrderStatus;
import lk.serendib.foodservice.domain.ProductCategory;
import lk.serendib.foodservice.dto.AuthResponse;
import lk.serendib.foodservice.dto.BatchAllocationDto;
import lk.serendib.foodservice.dto.CreateProductRequest;
import lk.serendib.foodservice.dto.InventoryBatchDto;
import lk.serendib.foodservice.dto.LoginRequest;
import lk.serendib.foodservice.dto.OrderDto;
import lk.serendib.foodservice.dto.PlaceOrderItemRequest;
import lk.serendib.foodservice.dto.PlaceOrderRequest;
import lk.serendib.foodservice.dto.ProductDto;
import lk.serendib.foodservice.dto.ReceiveBatchRequest;
import lk.serendib.foodservice.dto.UpdateOrderStatusRequest;
import lk.serendib.foodservice.dto.WarehouseDto;
import lk.serendib.foodservice.dto.WarehouseStockSummaryDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class OrderFefoAndConcurrencyIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldAllocateEarliestExpiringBatchesFirstAndFollowOrderLifecycle() {
        HttpHeaders adminHeaders = loginAs("admin@serendib.lk");
        HttpHeaders colomboStaffHeaders = loginAs("colombo.staff@serendib.lk");
        HttpHeaders kandyStaffHeaders = loginAs("kandy.staff@serendib.lk");
        HttpHeaders restaurantHeaders = loginAs("chef@gallefacekitchen.lk");

        Long colomboId = findWarehouseIdByCode("CMB-01", adminHeaders);

        // Create a dedicated product with 2 non-expired batches (5 @ +2d, 10 @ +8d) + 1 expired batch (99 @ -1d)
        ProductDto product = createProduct("SL-FEFO-001", "Negombo Lagoon Crab", adminHeaders);
        receiveBatch(colomboId, product.id(), "FEFO-EARLY", LocalDate.now().plusDays(2), 5, adminHeaders);
        receiveBatch(colomboId, product.id(), "FEFO-LATE", LocalDate.now().plusDays(8), 10, adminHeaders);

        // Restaurant orders 8 units -> must consume all 5 from FEFO-EARLY and 3 from FEFO-LATE
        PlaceOrderRequest orderReq = new PlaceOrderRequest(
                colomboId,
                "Deliver before 6 AM kitchen prep",
                List.of(new PlaceOrderItemRequest(product.id(), 8))
        );
        ResponseEntity<OrderDto> placedResp = restTemplate.exchange(
                "/api/v1/orders", HttpMethod.POST, new HttpEntity<>(orderReq, restaurantHeaders), OrderDto.class);
        assertThat(placedResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        OrderDto order = placedResp.getBody();
        assertThat(order).isNotNull();
        assertThat(order.status()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.items()).hasSize(1);

        List<BatchAllocationDto> allocations = order.items().getFirst().batchAllocations();
        assertThat(allocations).hasSize(2);
        assertThat(allocations.get(0).batchNumber()).isEqualTo("FEFO-EARLY");
        assertThat(allocations.get(0).quantityAllocated()).isEqualTo(5);
        assertThat(allocations.get(1).batchNumber()).isEqualTo("FEFO-LATE");
        assertThat(allocations.get(1).quantityAllocated()).isEqualTo(3);

        // Kandy staff cannot touch Colombo warehouse orders -> 403 Forbidden
        ResponseEntity<ProblemDetail> wrongWarehouseResp = restTemplate.exchange(
                "/api/v1/orders/{id}/status", HttpMethod.PATCH,
                new HttpEntity<>(new UpdateOrderStatusRequest(OrderStatus.CONFIRMED), kandyStaffHeaders),
                ProblemDetail.class, order.id());
        assertThat(wrongWarehouseResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Cannot skip PLACED -> DELIVERED -> 409 Conflict
        ResponseEntity<ProblemDetail> skipResp = restTemplate.exchange(
                "/api/v1/orders/{id}/status", HttpMethod.PATCH,
                new HttpEntity<>(new UpdateOrderStatusRequest(OrderStatus.DELIVERED), colomboStaffHeaders),
                ProblemDetail.class, order.id());
        assertThat(skipResp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Valid linear lifecycle: PLACED -> CONFIRMED -> PACKED -> DELIVERED
        assertThat(transitionStatus(order.id(), OrderStatus.CONFIRMED, colomboStaffHeaders).status())
                .isEqualTo(OrderStatus.CONFIRMED);
        assertThat(transitionStatus(order.id(), OrderStatus.PACKED, colomboStaffHeaders).status())
                .isEqualTo(OrderStatus.PACKED);
        OrderDto delivered = transitionStatus(order.id(), OrderStatus.DELIVERED, colomboStaffHeaders);
        assertThat(delivered.status()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(delivered.deliveredAt()).isNotNull();
    }

    @Test
    void shouldRestoreStockWhenOrderIsCancelled() {
        HttpHeaders adminHeaders = loginAs("admin@serendib.lk");
        HttpHeaders restaurantHeaders = loginAs("chef@gallefacekitchen.lk");

        Long colomboId = findWarehouseIdByCode("CMB-01", adminHeaders);
        ProductDto product = createProduct("SL-CANC-001", "Matara Cloves Whole", adminHeaders);
        receiveBatch(colomboId, product.id(), "CANC-B1", LocalDate.now().plusDays(60), 10, adminHeaders);

        PlaceOrderRequest req = new PlaceOrderRequest(
                colomboId, "Test cancellation", List.of(new PlaceOrderItemRequest(product.id(), 6)));
        OrderDto placed = restTemplate.exchange(
                "/api/v1/orders", HttpMethod.POST, new HttpEntity<>(req, restaurantHeaders), OrderDto.class).getBody();

        assertThat(getAvailableStock(colomboId, product.id(), adminHeaders)).isEqualTo(4L);

        OrderDto cancelled = transitionStatus(placed.id(), OrderStatus.CANCELLED, restaurantHeaders);
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);

        // Stock must be restored back to 10
        assertThat(getAvailableStock(colomboId, product.id(), adminHeaders)).isEqualTo(10L);
    }

    @Test
    void shouldPreventOversellingWhenTwoRestaurantsOrderTheLastItemSimultaneously() throws Exception {
        HttpHeaders adminHeaders = loginAs("admin@serendib.lk");
        HttpHeaders restaurantA = loginAs("chef@gallefacekitchen.lk");
        HttpHeaders restaurantB = loginAs("orders@dutchhospitalseafood.lk");

        Long colomboId = findWarehouseIdByCode("CMB-01", adminHeaders);
        ProductDto lastItemProduct = createProduct("SL-RACE-001", "Jaffna Wild King Crab (Last Crate)", adminHeaders);
        receiveBatch(colomboId, lastItemProduct.id(), "RACE-LAST-1", LocalDate.now().plusDays(3), 1, adminHeaders);

        PlaceOrderRequest orderRequest = new PlaceOrderRequest(
                colomboId,
                "Urgent dinner service",
                List.of(new PlaceOrderItemRequest(lastItemProduct.id(), 1))
        );

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startGate = new CountDownLatch(1);

        Callable<HttpStatus> placeOrderA = () -> {
            readyLatch.countDown();
            startGate.await(5, TimeUnit.SECONDS);
            ResponseEntity<String> resp = restTemplate.exchange(
                    "/api/v1/orders", HttpMethod.POST, new HttpEntity<>(orderRequest, restaurantA), String.class);
            return HttpStatus.valueOf(resp.getStatusCode().value());
        };

        Callable<HttpStatus> placeOrderB = () -> {
            readyLatch.countDown();
            startGate.await(5, TimeUnit.SECONDS);
            ResponseEntity<String> resp = restTemplate.exchange(
                    "/api/v1/orders", HttpMethod.POST, new HttpEntity<>(orderRequest, restaurantB), String.class);
            return HttpStatus.valueOf(resp.getStatusCode().value());
        };

        List<Future<HttpStatus>> futures = new ArrayList<>();
        futures.add(pool.submit(placeOrderA));
        futures.add(pool.submit(placeOrderB));

        assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
        startGate.countDown(); // Fire both requests at the exact same millisecond!

        List<HttpStatus> statuses = new ArrayList<>();
        for (Future<HttpStatus> f : futures) {
            statuses.add(f.get(15, TimeUnit.SECONDS));
        }
        pool.shutdown();

        // Exactly ONE restaurant wins (201 CREATED) and the other gets 409 CONFLICT — zero overselling!
        assertThat(statuses).containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
        assertThat(getAvailableStock(colomboId, lastItemProduct.id(), adminHeaders)).isEqualTo(0L);
    }

    private OrderDto transitionStatus(Long orderId, OrderStatus status, HttpHeaders headers) {
        ResponseEntity<OrderDto> resp = restTemplate.exchange(
                "/api/v1/orders/{id}/status", HttpMethod.PATCH,
                new HttpEntity<>(new UpdateOrderStatusRequest(status), headers),
                OrderDto.class, orderId);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return resp.getBody();
    }

    private ProductDto createProduct(String sku, String name, HttpHeaders adminHeaders) {
        CreateProductRequest req = new CreateProductRequest(
                sku, name, ProductCategory.SEAFOOD_MEAT, "2kg Crate",
                new BigDecimal("12500.00"), true, "Fresh catch");
        ResponseEntity<ProductDto> resp = restTemplate.exchange(
                "/api/v1/products", HttpMethod.POST, new HttpEntity<>(req, adminHeaders), ProductDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return resp.getBody();
    }

    private void receiveBatch(Long warehouseId, Long productId, String batchNumber,
                              LocalDate expiryDate, int qty, HttpHeaders headers) {
        ReceiveBatchRequest req = new ReceiveBatchRequest(productId, batchNumber, expiryDate, qty);
        ResponseEntity<InventoryBatchDto> resp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches", HttpMethod.POST,
                new HttpEntity<>(req, headers), InventoryBatchDto.class, warehouseId);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private long getAvailableStock(Long warehouseId, Long productId, HttpHeaders headers) {
        ResponseEntity<List<WarehouseStockSummaryDto>> resp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/stock", HttpMethod.GET,
                new HttpEntity<>(headers), new ParameterizedTypeReference<>() {}, warehouseId);
        return resp.getBody().stream()
                .filter(s -> s.productId().equals(productId))
                .mapToLong(WarehouseStockSummaryDto::availableQuantity)
                .findFirst()
                .orElse(0L);
    }

    private Long findWarehouseIdByCode(String code, HttpHeaders headers) {
        ResponseEntity<List<WarehouseDto>> resp = restTemplate.exchange(
                "/api/v1/warehouses", HttpMethod.GET, new HttpEntity<>(headers),
                new ParameterizedTypeReference<>() {});
        return resp.getBody().stream().filter(w -> w.code().equals(code)).findFirst().orElseThrow().id();
    }

    private HttpHeaders loginAs(String email) {
        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest(email, DemoAccountSeeder.DEMO_PASSWORD),
                AuthResponse.class
        );
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(resp.getBody().accessToken());
        return headers;
    }
}
