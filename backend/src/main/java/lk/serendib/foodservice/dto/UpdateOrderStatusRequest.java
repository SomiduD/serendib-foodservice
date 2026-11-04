package lk.serendib.foodservice.dto;

import jakarta.validation.constraints.NotNull;
import lk.serendib.foodservice.domain.OrderStatus;

public record UpdateOrderStatusRequest(
        @NotNull OrderStatus status
) {
}
