package lk.serendib.foodservice.controller;

import jakarta.validation.Valid;
import lk.serendib.foodservice.dto.CreateWarehouseRequest;
import lk.serendib.foodservice.dto.WarehouseDto;
import lk.serendib.foodservice.service.WarehouseService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping
    public List<WarehouseDto> listWarehouses() {
        return warehouseService.listActiveWarehouses();
    }

    @GetMapping("/{id}")
    public WarehouseDto getWarehouse(@PathVariable Long id) {
        return warehouseService.getWarehouse(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WarehouseDto createWarehouse(@Valid @RequestBody CreateWarehouseRequest request) {
        return warehouseService.createWarehouse(request);
    }
}
