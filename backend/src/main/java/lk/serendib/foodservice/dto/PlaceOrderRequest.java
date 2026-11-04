package lk.serendib.foodservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record PlaceOrderRequest(
        @NotNull Long warehouseId,
        String deliveryNotes,
        @NotEmpty @Valid List<PlaceOrderItemRequest> items
) {
}
