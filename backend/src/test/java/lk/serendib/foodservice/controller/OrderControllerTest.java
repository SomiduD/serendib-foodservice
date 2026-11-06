package lk.serendib.foodservice.controller;

import lk.serendib.foodservice.exception.GlobalExceptionHandler;
import lk.serendib.foodservice.exception.InsufficientStockException;
import lk.serendib.foodservice.security.CustomUserDetailsService;
import lk.serendib.foodservice.security.JwtAuthenticationFilter;
import lk.serendib.foodservice.security.JwtService;
import lk.serendib.foodservice.security.SecurityConfig;
import lk.serendib.foodservice.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, JwtAuthenticationFilter.class})
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void shouldRejectUnauthenticatedOrderPlacementWith401() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "warehouseId": 1, "items": [{ "productId": 1, "quantity": 2 }] }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    void shouldForbidWarehouseStaffFromPlacingOrders() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "warehouseId": 1, "items": [{ "productId": 1, "quantity": 2 }] }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));
    }

    @Test
    @WithMockUser(roles = "RESTAURANT")
    void shouldReturn400WhenOrderItemsEmpty() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "warehouseId": 1, "items": [] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));
    }

    @Test
    @WithMockUser(roles = "RESTAURANT")
    void shouldReturn409ProblemDetailOnInsufficientStock() throws Exception {
        when(orderService.placeOrder(any(), any()))
                .thenThrow(new InsufficientStockException("Insufficient non-expired stock"));

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "warehouseId": 1, "items": [{ "productId": 7, "quantity": 500 }] }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Insufficient Stock"));
    }
}
