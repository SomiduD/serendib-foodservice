package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.ProductCategory;

import java.math.BigDecimal;

public record ProductDto(
        Long id,
        String sku,
        String name,
        ProductCategory category,
        String unit,
        BigDecimal unitPriceLkr,
        boolean perishable,
        String description,
        boolean active
) {
    public static ProductDto from(Product product) {
        return new ProductDto(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory(),
                product.getUnit(),
                product.getUnitPriceLkr(),
                product.isPerishable(),
                product.getDescription(),
                product.isActive()
        );
    }
}
