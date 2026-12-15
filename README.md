# PolyglotMesh — GraalVM Multi-Language Runtime Sandbox

> **Zero-Serialization Polyglot Code Execution Platform** built with **Oracle GraalVM JDK 21**, **Spring Boot 3 (WebFlux)**, **Reactive MongoDB**, and **React + Monaco Editor**.

---

## 1. Project Architecture

```
+-------------------------------------------------------------------+
|  React + Monaco Editor Frontend (polyglotmesh-frontend)           |
|  - Python / JavaScript Tabs, Benchmarks UI, Script Library        |
+-------------------------------+-----------------------------------+
                                | HTTP / CORS (localhost:5173, :3000)
                                v
+-------------------------------------------------------------------+
|  Spring Boot 3 WebFlux API Layer (polyglot-webflux : Netty)       |
|  - ExecutionController      (/api/execute, /api/v1/execute)       |
|  - BenchmarkController      (/api/benchmark, /api/benchmark/...)  |
|  - MetricsController        (/api/metrics/startup)                |
|  - ScriptController         (/api/scripts CRUD)                   |
|  - ProductDataController    (/api/data/products, /api/data/execute|
|  - GlobalExceptionHandler   (Structured 400 / 404 / 429 / 503)    |
+---------------+-----------------------------------+---------------+
                |                                   |
     Non-blocking Reactor Streams       Schedulers.newBoundedElastic
     (ReactiveMongoRepository)          (polyglot-worker-* / benchmark)
                |                                   |
                v                                   v
+-------------------------------+   +-------------------------------+
| MongoDB 8.x (polyglotmesh)    |   | GraalVM Engine                |
| - scripts  (ScriptDocument)   |   | (polyglot-engine)             |
| - products (ProductDocument)  |   | - GraalPy 24.1 (Python 3.11)  |
+-------------------------------+   | - GraalJS 24.1 (ES2023)       |
                                    | - HostAccess Map Data Binding |
                                    | - Sandbox + Watchdog Timeout  |
                                    +-------------------------------+
```

---

## 2. Repository Structure & Team Ownership

| Directory | Module / Component | Primary Owner | Description |
| :--- | :--- | :--- | :--- |
| `polyglot-engine/` | GraalVM Execution & Benchmark Core | Aakash Verma | `PolyglotExecutionService`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, engine `StartupMetricsService`, `ProductDataBindingService`, Native Image agent metadata |
| `polyglot-webflux/` | Spring Boot 3 Reactive Backend | Meemansa Sakhla | Non-blocking REST APIs (`/api/*` & `/api/v1/*`), Reactor bounded thread isolation, Reactive MongoDB persistence (`scripts` & `products`), Spring AOT & Native reflection hints, integration tests, Postman suite |
| `polyglotmesh-frontend/` | React + Monaco Web UI | Sachin & Sai | Browser IDE, Monaco Editor tabs, execution console, and API consumer |

---

## 3. Environment Prerequisites

- **JDK:** Oracle GraalVM JDK 21 (`21.0.12` LTS verified)
- **Build Tool:** Apache Maven `3.9.15`
- **Database:** MongoDB Community Server (`8.3.x`) running on `localhost:27017`
- **Optional Native Toolchain (Windows x64):** Visual Studio 2022 Build Tools (`Desktop development with C++`, `cl.exe` x64) + **16 GB+ RAM required** for Native Image compilation (`polyglot-webflux.exe` / `-Pnative-full`). Spring Boot AOT passed locally, while full native compilation was blocked on `7.33 GB` host RAM (see [MongoDB & Native Image Guide](polyglot-webflux/docs/MONGODB_AND_NATIVE_GUIDE.md)).
- **Frontend Integration Status (`polyglotmesh-frontend/`):** Week 1–2 execution (`POST /api/v1/execute`) is wired in `src/App.jsx`; Week 3–4 frontend panels (`localStorage` scripts, `MOCK_MONGO_PRODUCTS`, and simulated `+ 16 ms` benchmark metrics) await teammate wiring to `/api/scripts`, `/api/data/*`, `/api/benchmark`, and `/api/metrics/startup` per [Frontend Integration Guide](polyglot-webflux/docs/FRONTEND_INTEGRATION_GUIDE.md).

---

## 4. Quick Start (Backend)

### 1. Install `polyglot-engine` into Local Maven Repository
```cmd
mvn -f polyglot-engine/pom.xml clean install -DskipTests
```

### 2. Verify MongoDB Connection
```cmd
mongosh --quiet --eval "db.adminCommand({ ping: 1 })"
```
Default URI configured via `MONGODB_URI` environment override in `polyglot-webflux/src/main/resources/application.yml`:
```yaml
spring:
  data:
    mongodb:
      uri: ${MONGODB_URI:mongodb://localhost:27017/polyglotmesh}
```

### 3. Run Automated Tests & Start WebFlux Server
```cmd
mvn -f polyglot-webflux/pom.xml test
mvn -f polyglot-webflux/pom.xml spring-boot:run
```
Server binds cleanly to `http://127.0.0.1:8080`. On startup, `DataSeeder` idempotently seeds **5 synthetic demonstration products** (`prod-101`..`prod-105`) into `polyglotmesh.products` when empty.

---

## 5. Complete REST API Contract (`/api` & `/api/v1`)

Every endpoint supports both canonical (`/api/...`) and versioned (`/api/v1/...`) paths:

| Method | Canonical Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Custom reactive application health response |
| `GET` | `/actuator/health` | Spring Boot Actuator health & probes |
| `GET` | `/api/languages` | Supported languages, Monaco IDs, timeout & code-size limits |
| `POST` | `/api/execute` | Non-blocking Python/JavaScript sandbox execution (supports optional `contextData`) |
| `GET` | `/api/execute/status` | Engine bridge status diagnostic |
| `POST` | `/api/benchmark` | Live GraalVM execution latency vs engine simulated REST baseline (`mockRestTimeMs`) |
| `POST` | `/api/benchmark/concurrency?tasks=10` | Parallel Virtual Thread concurrency suite (`tasks` bounded `1..50`) |
| `GET` | `/api/benchmark/status` | Benchmark & concurrency engine integration status |
| `GET` | `/api/metrics/startup` | Startup readiness duration (`startupDurationMs`, `processToReadyMs`) vs live `uptimeMs` |
| `POST` | `/api/scripts` | Save Python/JS script to MongoDB `scripts` (`201 Created`) |
| `GET` | `/api/scripts` | List saved scripts sorted newest-first by `updatedAt` |
| `GET` | `/api/scripts/{id}` | Retrieve saved script by ID (`404` if missing) |
| `PUT` | `/api/scripts/{id}` | Update script while preserving `createdAt` |
| `DELETE` | `/api/scripts/{id}` | Delete script (`204 No Content`) |
| `GET` | `/api/data/products` | Preview demonstration products from MongoDB `products` |
| `POST` | `/api/data/execute` | Load MongoDB product into shared Java `Map` (`contextData`), execute GraalVM script without JSON serialization, return `execution` + `mutatedData` |

---

## 6. Module Documentation & Guides

- **Detailed Backend Reference, Test & Performance Reports:** [polyglot-webflux/README.md](polyglot-webflux/README.md)
- **MongoDB & Native Image Guide:** [polyglot-webflux/docs/MONGODB_AND_NATIVE_GUIDE.md](polyglot-webflux/docs/MONGODB_AND_NATIVE_GUIDE.md)
- **Frontend Integration Contract:** [polyglot-webflux/docs/FRONTEND_INTEGRATION_GUIDE.md](polyglot-webflux/docs/FRONTEND_INTEGRATION_GUIDE.md)
- **Final Review Prep & Viva Guide:** [polyglot-webflux/docs/FINAL_PROJECT_REVIEW_PREP.md](polyglot-webflux/docs/FINAL_PROJECT_REVIEW_PREP.md)
- **Postman Collection:** [PolyglotMesh-WebFlux-API.postman_collection.json](polyglot-webflux/postman/PolyglotMesh-WebFlux-API.postman_collection.json)
