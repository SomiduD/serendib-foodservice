-- Phase 3: Orders, Order Items, and FEFO Batch Allocations

CREATE TABLE orders (
    id                 BIGSERIAL PRIMARY KEY,
    order_number       VARCHAR(40)    NOT NULL UNIQUE,
    restaurant_user_id BIGINT         NOT NULL REFERENCES users (id),
    warehouse_id       BIGINT         NOT NULL REFERENCES warehouses (id),
    status             VARCHAR(20)    NOT NULL,
    total_amount_lkr   NUMERIC(14, 2) NOT NULL CHECK (total_amount_lkr >= 0),
    delivery_notes     TEXT,
    placed_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    confirmed_at       TIMESTAMPTZ,
    packed_at          TIMESTAMPTZ,
    delivered_at       TIMESTAMPTZ,
    cancelled_at       TIMESTAMPTZ,
    version            BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT chk_order_status CHECK (status IN ('PLACED', 'CONFIRMED', 'PACKED', 'DELIVERED', 'CANCELLED'))
);

CREATE INDEX idx_orders_restaurant_user ON orders (restaurant_user_id, placed_at DESC);
CREATE INDEX idx_orders_warehouse_status ON orders (warehouse_id, status, placed_at DESC);

CREATE TABLE order_items (
    id             BIGSERIAL PRIMARY KEY,
    order_id       BIGINT         NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id     BIGINT         NOT NULL REFERENCES products (id),
    quantity       INT            NOT NULL CHECK (quantity > 0),
    unit_price_lkr NUMERIC(12, 2) NOT NULL CHECK (unit_price_lkr > 0),
    line_total_lkr NUMERIC(14, 2) NOT NULL CHECK (line_total_lkr > 0)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);

CREATE TABLE order_batch_allocations (
    id                 BIGSERIAL PRIMARY KEY,
    order_item_id      BIGINT NOT NULL REFERENCES order_items (id) ON DELETE CASCADE,
    inventory_batch_id BIGINT NOT NULL REFERENCES inventory_batches (id),
    quantity_allocated INT    NOT NULL CHECK (quantity_allocated > 0)
);

CREATE INDEX idx_allocations_order_item ON order_batch_allocations (order_item_id);
CREATE INDEX idx_allocations_batch ON order_batch_allocations (inventory_batch_id);
