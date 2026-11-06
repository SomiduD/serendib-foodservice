package lk.serendib.foodservice.domain;

import lk.serendib.foodservice.exception.InvalidOrderStateException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStatusUnitTest {

    @Test
    void shouldAllowLinearFulfillmentFlow() {
        assertThat(OrderStatus.PLACED.canTransitionTo(OrderStatus.CONFIRMED)).isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.PACKED)).isTrue();
        assertThat(OrderStatus.PACKED.canTransitionTo(OrderStatus.DELIVERED)).isTrue();
    }

    @Test
    void shouldRejectSkippedOrBackwardTransitions() {
        assertThat(OrderStatus.PLACED.canTransitionTo(OrderStatus.PACKED)).isFalse();
        assertThat(OrderStatus.PLACED.canTransitionTo(OrderStatus.DELIVERED)).isFalse();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.DELIVERED)).isFalse();
        assertThat(OrderStatus.PACKED.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
        assertThat(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED)).isFalse();
        assertThat(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.CONFIRMED)).isFalse();
    }

    @Test
    void shouldRecordTimestampsAndRejectInvalidOrderTransition() {
        Warehouse hub = new Warehouse("CMB-01", "Peliyagoda Cold Hub", "Colombo",
                "Western Province", "Peliyagoda", true);
        UserAccount restaurant = new UserAccount("chef@gallefacekitchen.lk", "hash",
                "Anushka", Role.RESTAURANT, "Galle Face Kitchen", "Colombo", null);

        Instant t0 = Instant.parse("2026-12-19T04:00:00Z");
        Order order = new Order("SRD-20261219-ABC123", restaurant, hub, "Morning delivery", t0);

        order.transitionTo(OrderStatus.CONFIRMED, t0.plusSeconds(60));
        order.transitionTo(OrderStatus.PACKED, t0.plusSeconds(120));
        order.transitionTo(OrderStatus.DELIVERED, t0.plusSeconds(180));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getConfirmedAt()).isEqualTo(t0.plusSeconds(60));
        assertThat(order.getPackedAt()).isEqualTo(t0.plusSeconds(120));
        assertThat(order.getDeliveredAt()).isEqualTo(t0.plusSeconds(180));

        assertThatThrownBy(() -> order.transitionTo(OrderStatus.CANCELLED, t0.plusSeconds(240)))
                .isInstanceOf(InvalidOrderStateException.class);
    }
}
