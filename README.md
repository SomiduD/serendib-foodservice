# Serendib Foodservice — B2B Restaurant Ordering & Inventory Platform

A production-style B2B foodservice distribution platform inspired by **Sysco** and built for the **Sri Lankan hospitality supply chain**. Restaurants, hotels, and cafes across Sri Lanka order wholesale ingredients from regional distribution hubs (Peliyagoda/Colombo, Peradeniya/Kandy, Karapitiya/Galle, Negombo) with **expiry-aware FEFO stock allocation** and **concurrency-safe inventory locking** that prevents overselling.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.4, Spring Data JPA, Spring Security (JWT), Flyway |
| Database | PostgreSQL 16 |
| Frontend | React 19, TypeScript, Vite (Phase 4) |
| Testing | JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL) |
| DevOps | Docker, Docker Compose, GitHub Actions (Phase 5) |

## 5-Phase Roadmap & Git Tags

| Phase | Git Tag | Milestone |
|---|---|---|
| **Phase 1** | `v0.1.0-phase1` | Foundation, PostgreSQL + Flyway schema, Sri Lankan warehouses, product catalog, batch-level stock API, Testcontainers integration tests |
| **Phase 2** | `v0.2.0-phase2` | Stateless JWT authentication & RBAC (`RESTAURANT`, `WAREHOUSE_STAFF`, `ADMIN`) |
| **Phase 3** | `v0.3.0-phase3` | Order lifecycle (`PLACED → CONFIRMED → PACKED → DELIVERED`), FEFO (earliest-expiring batch first) allocation, pessimistic locking (`SELECT FOR UPDATE`) + concurrency stress test proving zero overselling |
| **Phase 4** | `v0.4.0-phase4` | React + TypeScript role-based B2B portal (Restaurant ordering, Warehouse fulfillment & expiry alerts, Admin console) |
| **Phase 5** | `v1.0.0-phase5` | Multi-stage Dockerfiles, full-stack `docker-compose.yml`, Spring Boot Actuator, GitHub Actions CI/CD, and architecture guide |

## Sri Lankan Regional Distribution Hubs

| Code | Warehouse | Province | Focus |
|---|---|---|---|
| `CMB-01` | Peliyagoda Cold Hub | Western | Colombo hotels & restaurants, cold-chain meats/dairy/dry goods |
| `KDY-01` | Peradeniya Distribution Centre | Central | Kandy & Hill Country resorts, up-country produce & staples |
| `GLE-01` | Karapitiya Coastal Depot | Southern | Galle Fort & Southern coast hospitality |
| `NEG-01` | Negombo Seafood & Dry Hub | Western | Lagoon seafood, Negombo & airport corridor kitchens |

## Running Locally (Phase 1)

### 1. Start PostgreSQL
```bash
docker compose up -d postgres
```

### 2. Run the Spring Boot Backend
```bash
cd backend
./mvnw spring-boot:run        # Linux / macOS
.\mvnw.cmd spring-boot:run    # Windows PowerShell
```

### 3. Explore the API
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Warehouses: `GET http://localhost:8080/api/v1/warehouses`
- Product Catalog: `GET http://localhost:8080/api/v1/products`
- Warehouse Stock Summary (FEFO-aware, excludes expired): `GET http://localhost:8080/api/v1/warehouses/{warehouseId}/stock`
- Batch-level Stock Inspection: `GET http://localhost:8080/api/v1/warehouses/{warehouseId}/batches`

### 4. Run Integration Tests (Testcontainers)
Requires Docker Desktop running:
```bash
cd backend
./mvnw test                   # Linux / macOS
.\mvnw.cmd test               # Windows PowerShell
```
