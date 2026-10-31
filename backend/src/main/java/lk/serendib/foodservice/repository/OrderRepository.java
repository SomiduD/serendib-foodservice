package lk.serendib.foodservice.repository;

import lk.serendib.foodservice.domain.Order;
import lk.serendib.foodservice.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN FETCH o.warehouse
            JOIN FETCH o.restaurantUser
            WHERE o.id = :id
            """)
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT o FROM Order o
            JOIN FETCH o.warehouse
            JOIN FETCH o.restaurantUser
            WHERE (:restaurantUserId IS NULL OR o.restaurantUser.id = :restaurantUserId)
              AND (:warehouseId IS NULL OR o.warehouse.id = :warehouseId)
              AND (:status IS NULL OR o.status = :status)
            ORDER BY o.placedAt DESC, o.id DESC
            """)
    List<Order> findFilteredOrders(
            @Param("restaurantUserId") Long restaurantUserId,
            @Param("warehouseId") Long warehouseId,
            @Param("status") OrderStatus status
    );
}
