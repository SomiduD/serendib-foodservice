package lk.serendib.foodservice.controller;

import jakarta.validation.Valid;
import lk.serendib.foodservice.domain.OrderStatus;
import lk.serendib.foodservice.dto.OrderDto;
import lk.serendib.foodservice.dto.PlaceOrderRequest;
import lk.serendib.foodservice.dto.UpdateOrderStatusRequest;
import lk.serendib.foodservice.security.UserPrincipal;
import lk.serendib.foodservice.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto placeOrder(@Valid @RequestBody PlaceOrderRequest request,
                               @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.placeOrder(request, principal);
    }

    @GetMapping
    public List<OrderDto> listOrders(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) OrderStatus status
    ) {
        return orderService.listOrders(principal, warehouseId, status);
    }

    @GetMapping("/{id}")
    public OrderDto getOrder(@PathVariable Long id,
                             @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.getOrder(id, principal);
    }

    @PatchMapping("/{id}/status")
    public OrderDto updateOrderStatus(@PathVariable Long id,
                                      @Valid @RequestBody UpdateOrderStatusRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.updateOrderStatus(id, request.status(), principal);
    }
}
