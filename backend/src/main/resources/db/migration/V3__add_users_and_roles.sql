-- Phase 2: Users & Role-Based Access Control (RESTAURANT, WAREHOUSE_STAFF, ADMIN)

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    full_name       VARCHAR(120) NOT NULL,
    role            VARCHAR(30)  NOT NULL,
    restaurant_name VARCHAR(150),
    restaurant_city VARCHAR(80),
    warehouse_id    BIGINT REFERENCES warehouses (id),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_user_role CHECK (role IN ('RESTAURANT', 'WAREHOUSE_STAFF', 'ADMIN'))
);

CREATE INDEX idx_users_role ON users (role);
