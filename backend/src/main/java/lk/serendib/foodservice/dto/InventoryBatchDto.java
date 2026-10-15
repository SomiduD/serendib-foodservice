package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.InventoryBatch;

import java.time.Instant;
import java.time.LocalDate;

public record InventoryBatchDto(
        Long id,
        Long warehouseId,
        String warehouseCode,
        Long productId,
        String productSku,
        String productName,
        String batchNumber,
        LocalDate expiryDate,
        int quantityOnHand,
        boolean expired,
        Instant receivedAt
) {
    public static InventoryBatchDto from(InventoryBatch batch, LocalDate referenceDate) {
        return new InventoryBatchDto(
                batch.getId(),
                batch.getWarehouse().getId(),
                batch.getWarehouse().getCode(),
                batch.getProduct().getId(),
                batch.getProduct().getSku(),
                batch.getProduct().getName(),
                batch.getBatchNumber(),
                batch.getExpiryDate(),
                batch.getQuantityOnHand(),
                batch.isExpired(referenceDate),
                batch.getReceivedAt()
        );
    }
}
