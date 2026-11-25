# Architecture & Engineering Design — Serendib Foodservice

## System Overview

```mermaid
flowchart LR
    UI["React + TypeScript Portal (Nginx :3000)"] -->|/api/v1/*| API["Spring Boot 3.4 API (Java 21 :8080)"]
    API -->|JWT HS256 Filter| SEC["Spring Security 6 RBAC"]
    SEC --> SVC["Domain Services & FEFO Allocator"]
    SVC -->|JPA + SELECT FOR UPDATE| PG[("PostgreSQL 16 + Flyway")]
```

## 1. Expiry-Aware Stock Allocation (FEFO — First-Expired, First-Out)

Foodservice distributors cannot treat perishable stock (e.g., Negombo Lagoon Jumbo Prawns, Kotmale Butter, Nuwara Eliya Carrots) as a single integer counter.

- Stock is stored in `inventory_batches` keyed by `(warehouse_id, product_id, batch_number)` with an explicit `expiry_date`.
- A partial composite index `idx_inventory_batches_fefo ON inventory_batches (warehouse_id, product_id, expiry_date, id) WHERE quantity_on_hand > 0` keeps active FEFO scans fast and excludes depleted historical batches.
- Expired batches (`expiry_date < CURRENT_DATE` in `Asia/Colombo`) are automatically excluded from both `GET /api/v1/warehouses/{id}/stock` and order allocation.
- `FefoBatchAllocator` consumes the earliest-expiring eligible batch first and splits across multiple batches when required, persisting exact allocations in `order_batch_allocations` for food-safety recall traceability.

## 2. Zero Overselling Under Concurrency

When two restaurants simultaneously order the last remaining crate of an item:

1. **Deadlock Prevention (Global Lock Ordering)**: `OrderService.placeOrder` merges duplicate line items into a `TreeMap<Long, Integer>` sorted by `productId ASC` before acquiring any database locks.
2. **Row-Level Pessimistic Locking (`SELECT ... FOR UPDATE`)**: `InventoryBatchRepository.findSellableBatchesForUpdate` uses `@Lock(LockModeType.PESSIMISTIC_WRITE)` ordered by `(expiry_date ASC, id ASC)`. Transaction B blocks at the PostgreSQL row lock until Transaction A commits its deduction, then immediately reads `0` available units and returns `409 Conflict` (`InsufficientStockException`).
3. **Defense-in-Depth**: `@Version` optimistic locking on `InventoryBatch` + PostgreSQL `CHECK (quantity_on_hand >= 0)`.
4. **Verified by Concurrency Stress Test**: `OrderFefoAndConcurrencyIntegrationTest` uses `ExecutorService` + `CountDownLatch` against real PostgreSQL 16 (Testcontainers) to fire two simultaneous restaurant orders for the last single unit and asserts `{201 CREATED, 409 CONFLICT}` with final stock `0`.

## 3. Order Lifecycle State Machine

```
PLACED ──► CONFIRMED ──► PACKED ──► DELIVERED
   │            │
   └──► CANCELLED ◄──┘   (automatically restores allocated batch quantities)
```

- Enforced inside `OrderStatus` and `Order.transitionTo(...)`.
- Invalid transitions (e.g., skipping `PLACED → DELIVERED`) return `409 Conflict` RFC 7807 `ProblemDetail`.
- Cancellation locks the original `inventory_batches` rows in deterministic `id ASC` order and restores each `OrderBatchAllocation`.

## 4. Stateless JWT Authentication & RBAC

- `SessionCreationPolicy.STATELESS` with HS256-signed JWTs (`JJWT 0.12.6`).
- Three roles:
  - `RESTAURANT`: Browse catalog & warehouse stock, place orders, view/cancel own `PLACED` orders.
  - `WAREHOUSE_STAFF`: View & receive batches for their assigned regional hub, view expiring-soon alerts, fulfill hub orders (`CONFIRMED → PACKED → DELIVERED`).
  - `ADMIN`: Full cross-hub visibility, create warehouses and catalog products.
- Public `/api/v1/auth/register` always assigns `Role.RESTAURANT` to prevent privilege escalation.
