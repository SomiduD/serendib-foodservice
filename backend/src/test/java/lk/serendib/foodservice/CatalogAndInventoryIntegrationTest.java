package lk.serendib.foodservice;

import lk.serendib.foodservice.config.DemoAccountSeeder;
import lk.serendib.foodservice.domain.ProductCategory;
import lk.serendib.foodservice.dto.AuthResponse;
import lk.serendib.foodservice.dto.CreateProductRequest;
import lk.serendib.foodservice.dto.InventoryBatchDto;
import lk.serendib.foodservice.dto.LoginRequest;
import lk.serendib.foodservice.dto.ProductDto;
import lk.serendib.foodservice.dto.ReceiveBatchRequest;
import lk.serendib.foodservice.dto.WarehouseDto;
import lk.serendib.foodservice.dto.WarehouseStockSummaryDto;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogAndInventoryIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private HttpHeaders adminHeaders;

    @BeforeEach
    void authenticateAsAdmin() {
        ResponseEntity<AuthResponse> loginResp = restTemplate.postForEntity(
                "/api/v1/auth/login",
                new LoginRequest("admin@serendib.lk", DemoAccountSeeder.DEMO_PASSWORD),
                AuthResponse.class
        );
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminHeaders = new HttpHeaders();
        adminHeaders.setBearerAuth(loginResp.getBody().accessToken());
    }

    @Test
    void shouldListSeededSriLankanWarehouses() {
        ResponseEntity<List<WarehouseDto>> response = restTemplate.exchange(
                "/api/v1/warehouses",
                HttpMethod.GET,
                new HttpEntity<>(adminHeaders),
                new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .extracting(WarehouseDto::code)
                .contains("CMB-01", "GLE-01", "KDY-01", "NEG-01");
    }

    @Test
    void shouldFilterProductsByCategoryAndSearchKeyword() {
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "/api/v1/products?category=RICE_GRAINS&search=Keeri",
                HttpMethod.GET,
                new HttpEntity<>(adminHeaders),
                new ParameterizedTypeReference<>() {}
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) response.getBody().get("content");
        assertThat(content).hasSize(1);
        assertThat(content.getFirst().get("sku")).isEqualTo("SL-RICE-001");
    }

    @Test
    void shouldExcludeExpiredBatchesFromWarehouseStockSummaryAndOrderBatchesFefo() {
        Long colomboWarehouseId = findWarehouseIdByCode("CMB-01");

        ResponseEntity<List<WarehouseStockSummaryDto>> stockResponse = restTemplate.exchange(
                "/api/v1/warehouses/{id}/stock",
                HttpMethod.GET,
                new HttpEntity<>(adminHeaders),
                new ParameterizedTypeReference<>() {},
                colomboWarehouseId
        );

        assertThat(stockResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        WarehouseStockSummaryDto prawnsStock = stockResponse.getBody().stream()
                .filter(s -> s.sku().equals("SL-SEAF-001"))
                .findFirst()
                .orElseThrow();

        // Seeded CMB-01 prawns: 12 (+2d) + 25 (+6d) = 37 sellable; 8 (-2d) expired must be excluded
        assertThat(prawnsStock.availableQuantity()).isEqualTo(37L);
        assertThat(prawnsStock.activeBatchCount()).isEqualTo(2L);
        assertThat(prawnsStock.earliestExpiryDate()).isAfterOrEqualTo(LocalDate.now());

        ResponseEntity<List<InventoryBatchDto>> batchesResponse = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches?productId={productId}",
                HttpMethod.GET,
                new HttpEntity<>(adminHeaders),
                new ParameterizedTypeReference<>() {},
                colomboWarehouseId,
                prawnsStock.productId()
        );

        assertThat(batchesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<InventoryBatchDto> batches = batchesResponse.getBody();
        assertThat(batches).hasSize(2);
        assertThat(batches.get(0).batchNumber()).isEqualTo("CMB-PRWN-2026A");
        assertThat(batches.get(1).batchNumber()).isEqualTo("CMB-PRWN-2026B");
        assertThat(batches.get(0).expiryDate()).isBefore(batches.get(1).expiryDate());
    }

    @Test
    void shouldCreateProductReceiveBatchAndRejectDuplicateBatchNumber() {
        Long kandyWarehouseId = findWarehouseIdByCode("KDY-01");

        CreateProductRequest createProduct = new CreateProductRequest(
                "SL-SPIC-999",
                "Kandy Black Peppercorns",
                ProductCategory.SPICES_CONDIMENTS,
                "1kg Pack",
                new BigDecimal("4950.00"),
                false,
                "Estate-grown whole black peppercorns from Matale & Kandy."
        );
        ResponseEntity<ProductDto> productResp = restTemplate.exchange(
                "/api/v1/products", HttpMethod.POST,
                new HttpEntity<>(createProduct, adminHeaders), ProductDto.class);
        assertThat(productResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long productId = productResp.getBody().id();

        ReceiveBatchRequest receiveBatch = new ReceiveBatchRequest(
                productId,
                "KDY-PEPR-001",
                LocalDate.now().plusDays(120),
                25
        );
        ResponseEntity<InventoryBatchDto> batchResp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches", HttpMethod.POST,
                new HttpEntity<>(receiveBatch, adminHeaders), InventoryBatchDto.class, kandyWarehouseId);
        assertThat(batchResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(batchResp.getBody().quantityOnHand()).isEqualTo(25);

        ResponseEntity<ProblemDetail> duplicateResp = restTemplate.exchange(
                "/api/v1/warehouses/{id}/batches", HttpMethod.POST,
                new HttpEntity<>(receiveBatch, adminHeaders), ProblemDetail.class, kandyWarehouseId);
        assertThat(duplicateResp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    private Long findWarehouseIdByCode(String code) {
        ResponseEntity<List<WarehouseDto>> response = restTemplate.exchange(
                "/api/v1/warehouses",
                HttpMethod.GET,
                new HttpEntity<>(adminHeaders),
                new ParameterizedTypeReference<>() {}
        );
        return response.getBody().stream()
                .filter(w -> w.code().equals(code))
                .findFirst()
                .orElseThrow()
                .id();
    }
}
