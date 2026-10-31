package lk.serendib.foodservice.repository;

import jakarta.persistence.LockModeType;
import lk.serendib.foodservice.domain.InventoryBatch;
import lk.serendib.foodservice.dto.WarehouseStockSummaryDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatch, Long> {

    Optional<InventoryBatch> findByWarehouseIdAndProductIdAndBatchNumber(
            Long warehouseId, Long productId, String batchNumber);

    /**
     * Acquires PostgreSQL row-level pessimistic write locks (SELECT ... FOR UPDATE)
     * in deterministic FEFO order (expiry_date ASC, id ASC) to prevent overselling
     * and deadlocks under concurrent restaurant orders.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM InventoryBatch b
            WHERE b.warehouse.id = :warehouseId
              AND b.product.id = :productId
              AND b.quantityOnHand > 0
              AND b.expiryDate >= :today
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<InventoryBatch> findSellableBatchesForUpdate(
            @Param("warehouseId") Long warehouseId,
            @Param("productId") Long productId,
            @Param("today") LocalDate today
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM InventoryBatch b WHERE b.id IN :ids ORDER BY b.id ASC")
    List<InventoryBatch> findAllByIdInForUpdate(@Param("ids") List<Long> ids);

    @Query("""
            SELECT b FROM InventoryBatch b
            JOIN FETCH b.warehouse
            JOIN FETCH b.product
            WHERE b.warehouse.id = :warehouseId
              AND (:productId IS NULL OR b.product.id = :productId)
              AND (:includeExpired = true OR b.expiryDate >= :today)
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<InventoryBatch> findBatchesForWarehouse(
            @Param("warehouseId") Long warehouseId,
            @Param("productId") Long productId,
            @Param("includeExpired") boolean includeExpired,
            @Param("today") LocalDate today
    );

    @Query("""
            SELECT b FROM InventoryBatch b
            JOIN FETCH b.warehouse
            JOIN FETCH b.product
            WHERE b.warehouse.id = :warehouseId
              AND b.quantityOnHand > 0
              AND b.expiryDate >= :today
              AND b.expiryDate <= :cutoffDate
            ORDER BY b.expiryDate ASC, b.id ASC
            """)
    List<InventoryBatch> findExpiringSoon(
            @Param("warehouseId") Long warehouseId,
            @Param("today") LocalDate today,
            @Param("cutoffDate") LocalDate cutoffDate
    );

    @Query("""
            SELECT new lk.serendib.foodservice.dto.WarehouseStockSummaryDto(
                p.id,
                p.sku,
                p.name,
                p.category,
                p.unit,
                p.unitPriceLkr,
                p.perishable,
                SUM(b.quantityOnHand),
                MIN(b.expiryDate),
                COUNT(b.id)
            )
            FROM InventoryBatch b
            JOIN b.product p
            WHERE b.warehouse.id = :warehouseId
              AND p.active = true
              AND b.quantityOnHand > 0
              AND b.expiryDate >= :today
            GROUP BY p.id, p.sku, p.name, p.category, p.unit, p.unitPriceLkr, p.perishable
            ORDER BY p.name ASC
            """)
    List<WarehouseStockSummaryDto> findWarehouseStockSummary(
            @Param("warehouseId") Long warehouseId,
            @Param("today") LocalDate today
    );
}
