package lk.serendib.foodservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.serendib.foodservice.domain.ProductCategory;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 150) String name,
        @NotNull ProductCategory category,
        @NotBlank @Size(max = 40) String unit,
        @NotNull @DecimalMin(value = "0.01") BigDecimal unitPriceLkr,
        boolean perishable,
        String description
) {
}
