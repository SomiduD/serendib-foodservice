package lk.serendib.foodservice.controller;

import jakarta.validation.Valid;
import lk.serendib.foodservice.dto.InventoryBatchDto;
import lk.serendib.foodservice.dto.ReceiveBatchRequest;
import lk.serendib.foodservice.dto.WarehouseStockSummaryDto;
import lk.serendib.foodservice.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/warehouses/{warehouseId}")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/stock")
    public List<WarehouseStockSummaryDto> getWarehouseStock(@PathVariable Long warehouseId) {
        return inventoryService.getWarehouseStockSummary(warehouseId);
    }

    @GetMapping("/batches")
    public List<InventoryBatchDto> listBatches(
            @PathVariable Long warehouseId,
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "false") boolean includeExpired
    ) {
        return inventoryService.listBatches(warehouseId, productId, includeExpired);
    }

    @GetMapping("/batches/expiring-soon")
    public List<InventoryBatchDto> listExpiringSoon(
            @PathVariable Long warehouseId,
            @RequestParam(defaultValue = "7") int withinDays
    ) {
        return inventoryService.listExpiringSoon(warehouseId, withinDays);
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryBatchDto receiveBatch(
            @PathVariable Long warehouseId,
            @Valid @RequestBody ReceiveBatchRequest request
    ) {
        return inventoryService.receiveBatch(warehouseId, request);
    }
}
