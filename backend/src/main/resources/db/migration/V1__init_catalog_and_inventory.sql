-- Phase 1: Warehouses, Product Catalog, and Expiry-Aware Inventory Batches

CREATE TABLE warehouses (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(20)  NOT NULL UNIQUE,
    name         VARCHAR(120) NOT NULL,
    city         VARCHAR(80)  NOT NULL,
    province     VARCHAR(80)  NOT NULL,
    address      VARCHAR(255) NOT NULL,
    cold_storage BOOLEAN      NOT NULL DEFAULT TRUE,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    id             BIGSERIAL PRIMARY KEY,
    sku            VARCHAR(40)    NOT NULL UNIQUE,
    name           VARCHAR(150)   NOT NULL,
    category       VARCHAR(40)    NOT NULL,
    unit           VARCHAR(40)    NOT NULL,
    unit_price_lkr NUMERIC(12, 2) NOT NULL CHECK (unit_price_lkr > 0),
    perishable     BOOLEAN        NOT NULL DEFAULT FALSE,
    description    TEXT,
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_products_category ON products (category);

CREATE TABLE inventory_batches (
    id               BIGSERIAL PRIMARY KEY,
    warehouse_id     BIGINT      NOT NULL REFERENCES warehouses (id),
    product_id       BIGINT      NOT NULL REFERENCES products (id),
    batch_number     VARCHAR(60) NOT NULL,
    expiry_date      DATE        NOT NULL,
    quantity_on_hand INT         NOT NULL CHECK (quantity_on_hand >= 0),
    received_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uq_warehouse_product_batch UNIQUE (warehouse_id, product_id, batch_number)
);

-- Optimized for FEFO (First-Expired, First-Out) lookups and deterministic row-level locking
CREATE INDEX idx_inventory_batches_fefo
    ON inventory_batches (warehouse_id, product_id, expiry_date, id)
    WHERE quantity_on_hand > 0;
