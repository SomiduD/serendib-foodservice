package lk.serendib.foodservice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "inventory_batches",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_warehouse_product_batch",
                columnNames = {"warehouse_id", "product_id", "batch_number"}
        )
)
public class InventoryBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_number", nullable = false, length = 60)
    private String batchNumber;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt = Instant.now();

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    protected InventoryBatch() {
    }

    public InventoryBatch(Warehouse warehouse, Product product, String batchNumber,
                          LocalDate expiryDate, int quantityOnHand) {
        if (quantityOnHand < 0) {
            throw new IllegalArgumentException("quantityOnHand must be non-negative");
        }
        this.warehouse = warehouse;
        this.product = product;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.quantityOnHand = quantityOnHand;
        this.receivedAt = Instant.now();
    }

    public boolean isExpired(LocalDate referenceDate) {
        return expiryDate.isBefore(referenceDate);
    }

    public void addQuantity(int delta) {
        if (delta <= 0) {
            throw new IllegalArgumentException("Quantity addition must be positive");
        }
        this.quantityOnHand += delta;
    }

    public void deductQuantity(int delta) {
        if (delta <= 0) {
            throw new IllegalArgumentException("Quantity deduction must be positive");
        }
        if (delta > this.quantityOnHand) {
            throw new IllegalStateException("Cannot deduct more than quantityOnHand");
        }
        this.quantityOnHand -= delta;
    }

    public Long getId() {
        return id;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public Product getProduct() {
        return product;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Long getVersion() {
        return version;
    }
}
