package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.InventoryBatch;
import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.exception.InsufficientStockException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure FEFO (First-Expired, First-Out) allocation engine.
 * Expects batches already locked under PESSIMISTIC_WRITE inside an active transaction.
 */
@Component
public class FefoBatchAllocator {

    public record AllocationResult(InventoryBatch batch, int allocatedQuantity) {
    }

    public List<AllocationResult> allocate(Warehouse warehouse,
                                           Product product,
                                           List<InventoryBatch> candidateBatches,
                                           int requestedQuantity,
                                           LocalDate today) {
        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("Requested quantity must be positive");
        }

        // Defensively filter out expired/empty batches and enforce deterministic FEFO order
        List<InventoryBatch> eligible = candidateBatches.stream()
                .filter(b -> !b.isExpired(today) && b.getQuantityOnHand() > 0)
                .sorted(Comparator.comparing(InventoryBatch::getExpiryDate)
                        .thenComparing(b -> b.getId() != null ? b.getId() : Long.MAX_VALUE))
                .toList();

        int totalAvailable = eligible.stream().mapToInt(InventoryBatch::getQuantityOnHand).sum();
        if (totalAvailable < requestedQuantity) {
            throw new InsufficientStockException(
                    "Insufficient non-expired stock for " + product.getName() + " (" + product.getSku()
                            + ") at warehouse " + warehouse.getCode()
                            + ": requested " + requestedQuantity + ", available " + totalAvailable);
        }

        List<AllocationResult> allocations = new ArrayList<>();
        int remaining = requestedQuantity;

        for (InventoryBatch batch : eligible) {
            if (remaining == 0) {
                break;
            }
            int take = Math.min(remaining, batch.getQuantityOnHand());
            batch.deductQuantity(take);
            allocations.add(new AllocationResult(batch, take));
            remaining -= take;
        }

        return allocations;
    }
}
