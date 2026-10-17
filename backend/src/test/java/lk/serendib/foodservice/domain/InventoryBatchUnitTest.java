package lk.serendib.foodservice.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InventoryBatchUnitTest {

    private final Warehouse warehouse = new Warehouse(
            "CMB-01", "Peliyagoda Cold Hub", "Colombo", "Western Province", "Peliyagoda", true);
    private final Product product = new Product(
            "SL-SEAF-001", "Negombo Lagoon Jumbo Prawns", ProductCategory.SEAFOOD_MEAT,
            "2kg Chilled Pack", new BigDecimal("9800.00"), true, "Fresh prawns");

    @Test
    void shouldIdentifyExpiredAndValidBatchesUsingReferenceDate() {
        LocalDate today = LocalDate.of(2026, 12, 17);
        InventoryBatch expired = new InventoryBatch(warehouse, product, "B-EXP", today.minusDays(1), 5);
        InventoryBatch expiresToday = new InventoryBatch(warehouse, product, "B-TOD", today, 5);
        InventoryBatch fresh = new InventoryBatch(warehouse, product, "B-FRS", today.plusDays(3), 5);

        assertThat(expired.isExpired(today)).isTrue();
        assertThat(expiresToday.isExpired(today)).isFalse();
        assertThat(fresh.isExpired(today)).isFalse();
    }

    @Test
    void shouldDeductQuantityAndPreventNegativeStock() {
        InventoryBatch batch = new InventoryBatch(
                warehouse, product, "B-001", LocalDate.of(2026, 12, 25), 10);

        batch.deductQuantity(6);
        assertThat(batch.getQuantityOnHand()).isEqualTo(4);

        assertThatThrownBy(() -> batch.deductQuantity(5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("quantityOnHand");
    }
}
