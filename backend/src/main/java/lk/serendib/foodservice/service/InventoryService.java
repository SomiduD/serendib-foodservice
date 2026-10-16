package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.InventoryBatch;
import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.dto.InventoryBatchDto;
import lk.serendib.foodservice.dto.ReceiveBatchRequest;
import lk.serendib.foodservice.dto.WarehouseStockSummaryDto;
import lk.serendib.foodservice.exception.DuplicateResourceException;
import lk.serendib.foodservice.repository.InventoryBatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryBatchRepository batchRepository;
    private final WarehouseService warehouseService;
    private final ProductService productService;
    private final Clock clock;

    public InventoryService(InventoryBatchRepository batchRepository,
                            WarehouseService warehouseService,
                            ProductService productService,
                            Clock clock) {
        this.batchRepository = batchRepository;
        this.warehouseService = warehouseService;
        this.productService = productService;
        this.clock = clock;
    }

    public List<WarehouseStockSummaryDto> getWarehouseStockSummary(Long warehouseId) {
        warehouseService.findWarehouseEntity(warehouseId);
        LocalDate today = LocalDate.now(clock);
        return batchRepository.findWarehouseStockSummary(warehouseId, today);
    }

    public List<InventoryBatchDto> listBatches(Long warehouseId, Long productId, boolean includeExpired) {
        warehouseService.findWarehouseEntity(warehouseId);
        LocalDate today = LocalDate.now(clock);
        return batchRepository.findBatchesForWarehouse(warehouseId, productId, includeExpired, today).stream()
                .map(batch -> InventoryBatchDto.from(batch, today))
                .toList();
    }

    public List<InventoryBatchDto> listExpiringSoon(Long warehouseId, int withinDays) {
        if (withinDays < 0 || withinDays > 365) {
            throw new IllegalArgumentException("withinDays must be between 0 and 365");
        }
        warehouseService.findWarehouseEntity(warehouseId);
        LocalDate today = LocalDate.now(clock);
        LocalDate cutoff = today.plusDays(withinDays);
        return batchRepository.findExpiringSoon(warehouseId, today, cutoff).stream()
                .map(batch -> InventoryBatchDto.from(batch, today))
                .toList();
    }

    @Transactional
    public InventoryBatchDto receiveBatch(Long warehouseId, ReceiveBatchRequest request) {
        Warehouse warehouse = warehouseService.findWarehouseEntity(warehouseId);
        Product product = productService.findProductEntity(request.productId());
        String normalizedBatchNumber = request.batchNumber().trim().toUpperCase();

        batchRepository.findByWarehouseIdAndProductIdAndBatchNumber(warehouseId, product.getId(), normalizedBatchNumber)
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Batch " + normalizedBatchNumber + " already exists for product " + product.getSku()
                                    + " in warehouse " + warehouse.getCode());
                });

        InventoryBatch saved = batchRepository.save(new InventoryBatch(
                warehouse,
                product,
                normalizedBatchNumber,
                request.expiryDate(),
                request.quantity()
        ));
        return InventoryBatchDto.from(saved, LocalDate.now(clock));
    }
}
