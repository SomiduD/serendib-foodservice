package lk.serendib.foodservice.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ReceiveBatchRequest(
        @NotNull Long productId,
        @NotBlank @Size(max = 60) String batchNumber,
        @NotNull @FutureOrPresent LocalDate expiryDate,
        @Min(1) int quantity
) {
}
