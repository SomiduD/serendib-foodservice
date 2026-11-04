package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.Order;
import lk.serendib.foodservice.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(
        Long id,
        String orderNumber,
        OrderStatus status,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        Long restaurantUserId,
        String restaurantName,
        String restaurantEmail,
        BigDecimal totalAmountLkr,
        String deliveryNotes,
        Instant placedAt,
        Instant confirmedAt,
        Instant packedAt,
        Instant deliveredAt,
        Instant cancelledAt,
        List<OrderItemDto> items
) {
    public static OrderDto from(Order order) {
        return new OrderDto(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getWarehouse().getId(),
                order.getWarehouse().getCode(),
                order.getWarehouse().getName(),
                order.getRestaurantUser().getId(),
                order.getRestaurantUser().getRestaurantName() != null
                        ? order.getRestaurantUser().getRestaurantName()
                        : order.getRestaurantUser().getFullName(),
                order.getRestaurantUser().getEmail(),
                order.getTotalAmountLkr(),
                order.getDeliveryNotes(),
                order.getPlacedAt(),
                order.getConfirmedAt(),
                order.getPackedAt(),
                order.getDeliveredAt(),
                order.getCancelledAt(),
                order.getItems().stream()
                        .map(OrderItemDto::from)
                        .toList()
        );
    }
}
