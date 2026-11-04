package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.OrderItem;

import java.math.BigDecimal;
import java.util.List;

public record OrderItemDto(
        Long id,
        Long productId,
        String productSku,
        String productName,
        String unit,
        int quantity,
        BigDecimal unitPriceLkr,
        BigDecimal lineTotalLkr,
        List<BatchAllocationDto> batchAllocations
) {
    public static OrderItemDto from(OrderItem item) {
        return new OrderItemDto(
                item.getId(),
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getProduct().getUnit(),
                item.getQuantity(),
                item.getUnitPriceLkr(),
                item.getLineTotalLkr(),
                item.getBatchAllocations().stream()
                        .map(BatchAllocationDto::from)
                        .toList()
        );
    }
}
