# Serendib Foodservice — B2B Restaurant Ordering & Inventory Platform

A production-style B2B foodservice distribution platform inspired by **Sysco** and tailored for the **Sri Lankan hospitality supply chain**. Restaurants, hotels, and cafes across Sri Lanka order wholesale ingredients from regional distribution hubs (Peliyagoda/Colombo, Peradeniya/Kandy, Karapitiya/Galle, Negombo) with **expiry-aware FEFO stock allocation** and **concurrency-safe inventory locking** that prevents overselling.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.4, Spring Data JPA, Spring Security (JWT / JJWT 0.12), Flyway |
| Database | PostgreSQL 16 |
| Frontend | React 19, TypeScript, Vite, Nginx |
| Testing | JUnit 5, Spring Boot Test, Spring Security Test, Testcontainers (PostgreSQL) |
| DevOps | Multi-stage Docker, Docker Compose, GitHub Actions CI |

## 5-Phase Roadmap & Git Tags

| Phase | Git Tag | Milestone |
|---|---|---|
| **Phase 1** | `v0.1.0-phase1` | Foundation, PostgreSQL + Flyway schema, Sri Lankan warehouses, product catalog, batch-level stock API, Testcontainers tests |
| **Phase 2** | `v0.2.0-phase2` | Stateless JWT authentication & RBAC (`RESTAURANT`, `WAREHOUSE_STAFF`, `ADMIN`) + Sri Lankan demo accounts |
| **Phase 3** | `v0.3.0-phase3` | Order lifecycle (`PLACED → CONFIRMED → PACKED → DELIVERED`), FEFO (earliest-expiring batch first) allocation, `SELECT ... FOR UPDATE` locking + concurrency stress test proving zero overselling |
| **Phase 4** | `v0.4.0-phase4` | React + TypeScript role-based B2B portal (Restaurant ordering & cart, Warehouse fulfillment & expiry alerts, Admin console) |
| **Phase 5** | `v1.0.0-phase5` | Multi-stage Dockerfiles, full-stack `docker-compose.yml`, GitHub Actions CI, and architecture documentation |

> Deep-dive technical notes on FEFO, pessimistic locking, deadlock prevention, and JWT RBAC are in [ARCHITECTURE.md](./ARCHITECTURE.md).

## Sri Lankan Regional Distribution Hubs

| Code | Warehouse | Province | Focus |
|---|---|---|---|
| `CMB-01` | Peliyagoda Cold Hub | Western | Colombo hotels & restaurants, cold-chain meats/dairy/dry goods |
| `KDY-01` | Peradeniya Distribution Centre | Central | Kandy & Hill Country resorts, up-country produce & staples |
| `GLE-01` | Karapitiya Coastal Depot | Southern | Galle Fort & Southern coast hospitality |
| `NEG-01` | Negombo Seafood & Dry Hub | Western | Lagoon seafood, Negombo & airport corridor kitchens |

## Quick Start (Full Stack with Docker)

```bash
docker compose up --build
```
- **Web Portal (React + Nginx)**: `http://localhost:3000`
- **Backend REST API**: `http://localhost:8080`
- **Swagger UI (with Bearer JWT Authorize)**: `http://localhost:8080/swagger-ui.html`
- **Health Endpoint**: `http://localhost:8080/actuator/health`

## Local Development (Without Full Docker Build)

### 1. Start PostgreSQL
```bash
docker compose up -d postgres
```

### 2. Run Spring Boot Backend
```bash
cd backend
./mvnw spring-boot:run        # Linux / macOS
.\mvnw.cmd spring-boot:run    # Windows PowerShell
```

### 3. Run React Frontend
```bash
cd frontend
npm install
npm run dev                   # Runs on http://localhost:5173 (proxies /api -> :8080)
```

## Demo Accounts (Password: `Password@123`)

| Role | Email | Details |
|---|---|---|
| `ADMIN` | `admin@serendib.lk` | Nimal Perera — Operations Director |
| `WAREHOUSE_STAFF` | `colombo.staff@serendib.lk` | Kasun Jayawardena — Assigned to `CMB-01` (Peliyagoda Cold Hub) |
| `WAREHOUSE_STAFF` | `kandy.staff@serendib.lk` | Dilshan Bandara — Assigned to `KDY-01` (Peradeniya) |
| `RESTAURANT` | `chef@gallefacekitchen.lk` | Galle Face Heritage Kitchen (Colombo) |
| `RESTAURANT` | `orders@dutchhospitalseafood.lk` | Dutch Hospital Seafood Kitchen (Colombo) |
| `RESTAURANT` | `kitchen@kandyhills.lk` | Kandy Hills Bistro (Kandy) |

## Key API Endpoints

- `POST /api/v1/auth/login` · `POST /api/v1/auth/register` · `GET /api/v1/auth/me`
- `GET /api/v1/warehouses` · `POST /api/v1/warehouses` (`ADMIN`)
- `GET /api/v1/products` · `POST /api/v1/products` (`ADMIN`)
- `GET /api/v1/warehouses/{warehouseId}/stock` (FEFO-aware summary, excludes expired)
- `GET /api/v1/warehouses/{warehouseId}/batches` · `GET .../batches/expiring-soon` · `POST .../batches` (`WAREHOUSE_STAFF` / `ADMIN`)
- `POST /api/v1/orders` (`RESTAURANT` — FEFO allocation + `SELECT ... FOR UPDATE`)
- `GET /api/v1/orders` · `GET /api/v1/orders/{id}` (role-scoped)
- `PATCH /api/v1/orders/{id}/status` (`PLACED → CONFIRMED → PACKED → DELIVERED` or `CANCELLED`)

## Running Tests

```bash
# Backend fast unit + MockMvc security tests (no Docker needed)
cd backend
.\mvnw.cmd test "-Dtest=*UnitTest,*ControllerTest"

# Backend full suite including Testcontainers PostgreSQL & concurrency stress test (requires Docker)
.\mvnw.cmd test

# Frontend TypeScript check & production build
cd frontend
npm run build
```
