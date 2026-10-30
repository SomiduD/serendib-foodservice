package lk.serendib.foodservice.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPriceLkr;

    @Column(name = "line_total_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotalLkr;

    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderBatchAllocation> batchAllocations = new ArrayList<>();

    protected OrderItem() {
    }

    public OrderItem(Product product, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Order item quantity must be positive");
        }
        this.product = product;
        this.quantity = quantity;
        this.unitPriceLkr = product.getUnitPriceLkr();
        this.lineTotalLkr = this.unitPriceLkr.multiply(BigDecimal.valueOf(quantity));
    }

    void attachToOrder(Order order) {
        this.order = order;
    }

    public void addAllocation(InventoryBatch batch, int allocatedQuantity) {
        this.batchAllocations.add(new OrderBatchAllocation(this, batch, allocatedQuantity));
    }

    public Long getId() {
        return id;
    }

    public Order getOrder() {
        return order;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPriceLkr() {
        return unitPriceLkr;
    }

    public BigDecimal getLineTotalLkr() {
        return lineTotalLkr;
    }

    public List<OrderBatchAllocation> getBatchAllocations() {
        return Collections.unmodifiableList(batchAllocations);
    }
}
