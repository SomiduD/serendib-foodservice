package lk.serendib.foodservice;

import lk.serendib.foodservice.config.DemoAccountSeeder;
import lk.serendib.foodservice.domain.ProductCategory;
import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.dto.AuthResponse;
import lk.serendib.foodservice.dto.CreateProductRequest;
import lk.serendib.foodservice.dto.LoginRequest;
import lk.serendib.foodservice.dto.ProductDto;
import lk.serendib.foodservice.dto.RegisterRestaurantRequest;
import lk.serendib.foodservice.dto.UserProfileDto;
import lk.serendib.foodservice.dto.WarehouseDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuthAndRbacIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldRejectUnauthenticatedAccessToProtectedEndpoints() {
        ResponseEntity<ProblemDetail> response = restTemplate.getForEntity(
                "/api/v1/warehouses", ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRegisterRestaurantFetchProfileAndEnforceRoleRestrictions() {
        RegisterRestaurantRequest register = new RegisterRestaurantRequest(
                "chef@upaliscolombo.lk",
                "CeylonSpice@2026",
                "Saman Wijesekera",
                "Upali's by Nawaloka",
                "Colombo"
        );

        ResponseEntity<AuthResponse> registerResp = restTemplate.postForEntity(
                "/api/v1/auth/register", register, AuthResponse.class);
        assertThat(registerResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(registerResp.getBody()).isNotNull();
        assertThat(registerResp.getBody().user().role()).isEqualTo(Role.RESTAURANT);

        HttpHeaders restaurantHeaders = bearerHeaders(registerResp.getBody().accessToken());

        // Restaurant can view own profile
        ResponseEntity<UserProfileDto> meResp = restTemplate.exchange(
                "/api/v1/auth/me", HttpMethod.GET, new HttpEntity<>(restaurantHeaders), UserProfileDto.class);
        assertThat(meResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResp.getBody().restaurantName()).isEqualTo("Upali's by Nawaloka");

        // Restaurant can browse warehouses
        ResponseEntity<List<WarehouseDto>> whResp = restTemplate.exchange(
                "/api/v1/warehouses", HttpMethod.GET, new HttpEntity<>(restaurantHeaders),
                new ParameterizedTypeReference<>() {});
        assertThat(whResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Long colomboId = whResp.getBody().getFirst().id();

        // Restaurant is forbidden from viewing internal batch details
        ResponseEntity<ProblemDetail> batchResp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches", HttpMethod.GET,
                new HttpEntity<>(restaurantHeaders), ProblemDetail.class, colomboId);
        assertThat(batchResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Restaurant is forbidden from creating catalog products
        CreateProductRequest newProduct = new CreateProductRequest(
                "SL-TEST-403", "Unauthorized Spice", ProductCategory.SPICES_CONDIMENTS,
                "1kg", new BigDecimal("1000.00"), false, "Should be rejected");
        ResponseEntity<ProblemDetail> createResp = restTemplate.exchange(
                "/api/v1/products", HttpMethod.POST,
                new HttpEntity<>(newProduct, restaurantHeaders), ProblemDetail.class);
        assertThat(createResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldAllowWarehouseStaffBatchAccessButRestrictProductCreationToAdmin() {
        String staffToken = login("colombo.staff@serendib.lk", DemoAccountSeeder.DEMO_PASSWORD);
        HttpHeaders staffHeaders = bearerHeaders(staffToken);

        ResponseEntity<List<WarehouseDto>> whResp = restTemplate.exchange(
                "/api/v1/warehouses", HttpMethod.GET, new HttpEntity<>(staffHeaders),
                new ParameterizedTypeReference<>() {});
        Long colomboId = whResp.getBody().stream()
                .filter(w -> w.code().equals("CMB-01")).findFirst().orElseThrow().id();

        // Warehouse staff CAN inspect batches
        ResponseEntity<String> batchesResp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches", HttpMethod.GET,
                new HttpEntity<>(staffHeaders), String.class, colomboId);
        assertThat(batchesResp.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Warehouse staff CANNOT create products (ADMIN only)
        CreateProductRequest productReq = new CreateProductRequest(
                "SL-SPIC-777", "Matara Cardamom Pods", ProductCategory.SPICES_CONDIMENTS,
                "500g Pack", new BigDecimal("6400.00"), false, "Fragrant green cardamom");
        ResponseEntity<ProblemDetail> staffCreateResp = restTemplate.exchange(
                "/api/v1/products", HttpMethod.POST,
                new HttpEntity<>(productReq, staffHeaders), ProblemDetail.class);
        assertThat(staffCreateResp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Admin CAN create products
        String adminToken = login("admin@serendib.lk", DemoAccountSeeder.DEMO_PASSWORD);
        ResponseEntity<ProductDto> adminCreateResp = restTemplate.exchange(
                "/api/v1/products", HttpMethod.POST,
                new HttpEntity<>(productReq, bearerHeaders(adminToken)), ProductDto.class);
        assertThat(adminCreateResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(adminCreateResp.getBody().sku()).isEqualTo("SL-SPIC-777");
    }

    @Test
    void shouldReturn401OnInvalidCredentials() {
        ResponseEntity<ProblemDetail> response = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest("admin@serendib.lk", "WrongPassword!"),
                ProblemDetail.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private String login(String email, String password) {
        ResponseEntity<AuthResponse> resp = restTemplate.postForEntity(
                "/api/v1/auth/login", new LoginRequest(email, password), AuthResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        return resp.getBody().accessToken();
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
