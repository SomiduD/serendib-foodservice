package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.OrderBatchAllocation;

import java.time.LocalDate;

public record BatchAllocationDto(
        Long batchId,
        String batchNumber,
        LocalDate expiryDate,
        int quantityAllocated
) {
    public static BatchAllocationDto from(OrderBatchAllocation allocation) {
        return new BatchAllocationDto(
                allocation.getInventoryBatch().getId(),
                allocation.getInventoryBatch().getBatchNumber(),
                allocation.getInventoryBatch().getExpiryDate(),
                allocation.getQuantityAllocated()
        );
    }
}
