package lk.serendib.foodservice.controller;

import lk.serendib.foodservice.dto.WarehouseDto;
import lk.serendib.foodservice.exception.DuplicateResourceException;
import lk.serendib.foodservice.exception.GlobalExceptionHandler;
import lk.serendib.foodservice.service.WarehouseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarehouseController.class)
@Import(GlobalExceptionHandler.class)
class WarehouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WarehouseService warehouseService;

    @Test
    void shouldReturnActiveWarehouses() throws Exception {
        when(warehouseService.listActiveWarehouses()).thenReturn(List.of(
                new WarehouseDto(1L, "CMB-01", "Peliyagoda Cold Hub", "Colombo",
                        "Western Province", "Peliyagoda", true, true)
        ));

        mockMvc.perform(get("/api/v1/warehouses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CMB-01"))
                .andExpect(jsonPath("$[0].city").value("Colombo"));
    }

    @Test
    void shouldReturnProblemDetailOnValidationFailure() throws Exception {
        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors.code").exists());
    }

    @Test
    void shouldReturnConflictOnDuplicateWarehouseCode() throws Exception {
        when(warehouseService.createWarehouse(any()))
                .thenThrow(new DuplicateResourceException("Warehouse already exists with code: CMB-01"));

        mockMvc.perform(post("/api/v1/warehouses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "CMB-01",
                                  "name": "Duplicate Hub",
                                  "city": "Colombo",
                                  "province": "Western Province",
                                  "address": "Colombo 01",
                                  "coldStorage": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate Resource"));
    }
}
