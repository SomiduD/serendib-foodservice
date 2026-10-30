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

@Entity
@Table(name = "order_batch_allocations")
public class OrderBatchAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventory_batch_id", nullable = false)
    private InventoryBatch inventoryBatch;

    @Column(name = "quantity_allocated", nullable = false)
    private int quantityAllocated;

    protected OrderBatchAllocation() {
    }

    public OrderBatchAllocation(OrderItem orderItem, InventoryBatch inventoryBatch, int quantityAllocated) {
        if (quantityAllocated <= 0) {
            throw new IllegalArgumentException("Allocated quantity must be positive");
        }
        this.orderItem = orderItem;
        this.inventoryBatch = inventoryBatch;
        this.quantityAllocated = quantityAllocated;
    }

    public Long getId() {
        return id;
    }

    public OrderItem getOrderItem() {
        return orderItem;
    }

    public InventoryBatch getInventoryBatch() {
        return inventoryBatch;
    }

    public int getQuantityAllocated() {
        return quantityAllocated;
    }
}
