package lk.serendib.foodservice.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lk.serendib.foodservice.exception.InvalidOrderStateException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_user_id", nullable = false)
    private UserAccount restaurantUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "total_amount_lkr", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmountLkr = BigDecimal.ZERO;

    @Column(name = "delivery_notes", columnDefinition = "TEXT")
    private String deliveryNotes;

    @Column(name = "placed_at", nullable = false, updatable = false)
    private Instant placedAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "packed_at")
    private Instant packedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(String orderNumber, UserAccount restaurantUser, Warehouse warehouse,
                 String deliveryNotes, Instant placedAt) {
        this.orderNumber = orderNumber;
        this.restaurantUser = restaurantUser;
        this.warehouse = warehouse;
        this.status = OrderStatus.PLACED;
        this.deliveryNotes = deliveryNotes;
        this.placedAt = placedAt;
        this.totalAmountLkr = BigDecimal.ZERO;
    }

    public void addItem(OrderItem item) {
        item.attachToOrder(this);
        this.items.add(item);
        this.totalAmountLkr = this.totalAmountLkr.add(item.getLineTotalLkr());
    }

    public void transitionTo(OrderStatus target, Instant timestamp) {
        if (!this.status.canTransitionTo(target)) {
            throw new InvalidOrderStateException(
                    "Cannot transition order " + orderNumber + " from " + this.status + " to " + target);
        }
        this.status = target;
        switch (target) {
            case CONFIRMED -> this.confirmedAt = timestamp;
            case PACKED -> this.packedAt = timestamp;
            case DELIVERED -> this.deliveredAt = timestamp;
            case CANCELLED -> this.cancelledAt = timestamp;
            case PLACED -> { /* initial state */ }
        }
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public UserAccount getRestaurantUser() {
        return restaurantUser;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmountLkr() {
        return totalAmountLkr;
    }

    public String getDeliveryNotes() {
        return deliveryNotes;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public Instant getPackedAt() {
        return packedAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public Long getVersion() {
        return version;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
