package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.InventoryBatch;
import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.ProductCategory;
import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.exception.InsufficientStockException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FefoBatchAllocatorUnitTest {

    private final FefoBatchAllocator allocator = new FefoBatchAllocator();
    private final Warehouse hub = new Warehouse(
            "CMB-01", "Peliyagoda Cold Hub", "Colombo", "Western Province", "Peliyagoda", true);
    private final Product prawns = new Product(
            "SL-SEAF-001", "Negombo Lagoon Jumbo Prawns", ProductCategory.SEAFOOD_MEAT,
            "2kg Chilled Pack", new BigDecimal("9800.00"), true, "Fresh prawns");

    @Test
    void shouldAllocateEarliestExpiringBatchesFirstAndIgnoreExpiredStock() {
        LocalDate today = LocalDate.of(2026, 12, 19);
        InventoryBatch expired = new InventoryBatch(hub, prawns, "B-EXP", today.minusDays(1), 50);
        InventoryBatch later = new InventoryBatch(hub, prawns, "B-LATE", today.plusDays(10), 20);
        InventoryBatch earliest = new InventoryBatch(hub, prawns, "B-EARLY", today.plusDays(2), 10);

        List<FefoBatchAllocator.AllocationResult> result = allocator.allocate(
                hub, prawns, List.of(later, expired, earliest), 14, today);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).batch().getBatchNumber()).isEqualTo("B-EARLY");
        assertThat(result.get(0).allocatedQuantity()).isEqualTo(10);
        assertThat(result.get(1).batch().getBatchNumber()).isEqualTo("B-LATE");
        assertThat(result.get(1).allocatedQuantity()).isEqualTo(4);

        assertThat(earliest.getQuantityOnHand()).isEqualTo(0);
        assertThat(later.getQuantityOnHand()).isEqualTo(16);
        assertThat(expired.getQuantityOnHand()).isEqualTo(50);
    }

    @Test
    void shouldThrowInsufficientStockWithoutMutatingAnyBatch() {
        LocalDate today = LocalDate.of(2026, 12, 19);
        InventoryBatch expired = new InventoryBatch(hub, prawns, "B-EXP", today.minusDays(2), 100);
        InventoryBatch valid = new InventoryBatch(hub, prawns, "B-VALID", today.plusDays(3), 5);

        assertThatThrownBy(() -> allocator.allocate(hub, prawns, List.of(expired, valid), 6, today))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("requested 6, available 5");

        // Verify zero side effects on failure
        assertThat(valid.getQuantityOnHand()).isEqualTo(5);
        assertThat(expired.getQuantityOnHand()).isEqualTo(100);
    }
}
