## My domain is java development but due to unavailability of this domain i am selecting web development domain. Pls issue my certificate for java development domain.

# PolyglotMesh — GraalVM Multi-Language Runtime Sandbox

> **Zero-Serialization Polyglot Code Execution Platform** built with **Oracle GraalVM JDK 21 (Truffle)**, **Spring Boot 3 (WebFlux)**, **Reactive MongoDB**, and **React + Microsoft Monaco Editor**.

---

## 1. Problem & Solution

Traditional polyglot enterprise systems deploy Java, Python, and JavaScript in separate Docker containers communicating over REST or gRPC, introducing network latency, serialization overhead, and operational complexity.

**PolyglotMesh** executes **Python** and **JavaScript** natively inside the **same Java 21 JVM memory space** using GraalVM and the Truffle framework—exposing a non-blocking **Spring Boot 3 WebFlux** API and a VS Code-style **React + Monaco Editor** browser IDE.

---

## 2. System Architecture

```text
+-------------------------------------------------------------------+
|  React + Monaco Editor Frontend (polyglotmesh-frontend :5173)     |
|  - Python / JS Tabs, Metrics Cards, Saved Scripts, Data Binding   |
+-------------------------------+-----------------------------------+
                                | HTTP / CORS (localhost:5173, :3000)
                                v
+-------------------------------------------------------------------+
|  Spring Boot 3 WebFlux API Layer (polyglot-webflux :8080 / Netty) |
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

## 3. Key Features

- **In-Memory Multi-Language Execution:** Runs Python (`GraalPy 24.1`) and JavaScript (`GraalJS 24.1`) inside the JVM with stdout/stderr stream capture.
- **Strict Security Sandbox & Watchdog:** Blocks host filesystem access (`allowIO(false)`), native C extensions (`allowNativeAccess(false)`), OS subprocess spawning (`allowCreateProcess(false)`), and thread spawning (`allowCreateThread(false)`), plus an asynchronous watchdog that aborts infinite loops (`context.close(true)`).
- **Zero-Serialization Data Binding:** Shares native Java `Map` objects (`contextData`) directly with Python/JS in JVM RAM without JSON serialization overhead.
- **Non-Blocking Reactive API:** Spring Boot 3 WebFlux offloads blocking GraalVM work onto dedicated bounded worker schedulers so Netty event loops stay non-blocking.
- **Benchmarking & Java 21 Virtual Threads:** Compares Polyglot execution latency vs. simulated REST overhead and runs multi-threaded Virtual Thread load tests.
- **GraalVM Native Image (AOT):** Includes `native-maven-plugin` profiles and `META-INF/native-image/` metadata (`polyglot-engine.exe` verified with `0 ms` engine init and `12 ms` JS run).
- **Browser IDE (`React` + `Monaco Editor`):** Multi-language syntax-highlighted editor, split-pane console, performance metric cards, saved scripts sidebar, and data-binding toggle.

---

## 4. Repository Structure & Team

| Directory | Module / Component | Description |
| :--- | :--- | :--- |
| `polyglot-engine/` | GraalVM Execution & Benchmark Core | `PolyglotExecutionService`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, `StartupMetricsService`, `MockMongoService`, `ProductDataBindingService`, `ScriptStorageService`, Native Image AOT config |
| `polyglot-webflux/` | Spring Boot 3 Reactive Backend | Non-blocking REST APIs (`/api/*` & `/api/v1/*`), Reactor bounded thread isolation, Reactive MongoDB persistence (`scripts` & `products`), Spring AOT hints, integration tests, Postman suite |
| `polyglotmesh-frontend/` | React + Monaco Web UI | Vite + React IDE with `@monaco-editor/react`, language tabs, metrics cards, saved scripts sidebar, and `contextData` binding toggle |

**Team Contributors (Infotact Solutions Internship):** Aakash Verma, Meemansa Sakhla, Sachin Rathod, Koduri Saisriram.

---

## 5. Prerequisites

- **JDK:** Oracle GraalVM JDK 21 (`21.0.12` LTS verified; `JAVA_HOME` configured)
- **Build Tool:** Apache Maven `3.9+`
- **Node.js & npm:** Node.js `18+` / `24+` (for `polyglotmesh-frontend`)
- **Database:** MongoDB Community Server running on `localhost:27017` (for `polyglot-webflux` persistence)
- **Optional Native Image Toolchain (Windows x64):** Visual Studio Build Tools (`Desktop development with C++`, `cl.exe` x64). *Note: Dual-language GraalPy + WebFlux AOT builds require 16 GB+ RAM; the lightweight `polyglot-engine` Java + GraalJS native binary compiles on 8 GB hosts.*

---

## 6. Quick Start

### Step 1: Install Core `polyglot-engine` into Local Maven Repository
```powershell
mvn -f polyglot-engine/pom.xml clean install -DskipTests
```

*(Optional — run standalone 4-week engine showcase directly):*
```powershell
cd polyglot-engine
mvn exec:java "-Dexec.mainClass=com.polyglotmesh.Main"
```

*(Optional — compile standalone `polyglot-engine.exe` in **x64 Native Tools Command Prompt**):*
```bat
cd polyglot-engine
mvn -Pnative clean package
target\polyglot-engine.exe
```

### Step 2: Verify MongoDB & Start Spring Boot WebFlux Backend
```powershell
mongosh --quiet --eval "db.adminCommand({ ping: 1 })"
mvn -f polyglot-webflux/pom.xml test
mvn -f polyglot-webflux/pom.xml spring-boot:run
```
Backend starts at **`http://127.0.0.1:8080`** and seeds 5 demonstration products (`prod-101`..`prod-105`) into `polyglotmesh.products` on startup.

### Step 3: Start React + Monaco Frontend IDE
```powershell
cd polyglotmesh-frontend
npm install
npm run dev
```
Open **`http://localhost:5173`** in your browser.

---

## 7. Complete REST API Contract (`/api` & `/api/v1`)

Every endpoint supports both `/api/...` and `/api/v1/...` paths:

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Application health response |
| `GET` | `/actuator/health` | Spring Boot Actuator health & probes |
| `GET` | `/api/languages` | Supported languages, Monaco IDs, timeout & code-size limits |
| `POST` | `/api/execute` | Non-blocking Python/JS sandbox execution (supports optional `contextData`) |
| `GET` | `/api/execute/status` | Engine bridge status diagnostic (`integrationState: "INTEGRATED"`) |
| `POST` | `/api/benchmark` | Live GraalVM execution latency vs. simulated REST baseline (`mockRestTimeMs`) |
| `POST` | `/api/benchmark/concurrency?tasks=10` | Parallel Virtual Thread concurrency suite (`tasks` bounded `1..50`) |
| `GET` | `/api/benchmark/status` | Benchmark & concurrency engine integration status |
| `GET` | `/api/metrics/startup` | Startup readiness duration & live runtime uptime |
| `POST` | `/api/scripts` | Save Python/JS script to MongoDB `scripts` (`201 Created`) |
| `GET` | `/api/scripts` | List saved scripts sorted newest-first by `updatedAt` |
| `GET` | `/api/scripts/{id}` | Retrieve saved script by ID (`404` if missing) |
| `PUT` | `/api/scripts/{id}` | Update script while preserving `createdAt` |
| `DELETE` | `/api/scripts/{id}` | Delete script (`204 No Content`) |
| `GET` | `/api/data/products` | Preview demonstration products from MongoDB `products` |
| `POST` | `/api/data/execute` | Load MongoDB product into shared Java `Map` (`contextData`), execute GraalVM script without JSON serialization, return `execution` + `mutatedData` |

---

## 8. Additional Documentation & Resources

- **Backend Technical Reference & Reports:** [polyglot-webflux/README.md](polyglot-webflux/README.md)
- **MongoDB & Native Image Guide:** [polyglot-webflux/docs/MONGODB_AND_NATIVE_GUIDE.md](polyglot-webflux/docs/MONGODB_AND_NATIVE_GUIDE.md)
- **Frontend Integration Contract:** [polyglot-webflux/docs/FRONTEND_INTEGRATION_GUIDE.md](polyglot-webflux/docs/FRONTEND_INTEGRATION_GUIDE.md)
- **Final Project Review Prep:** [polyglot-webflux/docs/FINAL_PROJECT_REVIEW_PREP.md](polyglot-webflux/docs/FINAL_PROJECT_REVIEW_PREP.md)
- **Postman Collection:** [PolyglotMesh-WebFlux-API.postman_collection.json](polyglot-webflux/postman/PolyglotMesh-WebFlux-API.postman_collection.json)