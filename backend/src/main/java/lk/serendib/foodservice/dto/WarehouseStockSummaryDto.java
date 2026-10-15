package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.ProductCategory;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WarehouseStockSummaryDto(
        Long productId,
        String sku,
        String productName,
        ProductCategory category,
        String unit,
        BigDecimal unitPriceLkr,
        boolean perishable,
        long availableQuantity,
        LocalDate earliestExpiryDate,
        long activeBatchCount
) {
}
