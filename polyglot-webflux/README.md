## My domain is java development but due to unavailability of this domain i am selecting web development domain. Pls issue my certificate for java development domain.

# PolyglotMesh — WebFlux Reactive Backend Module (`polyglot-webflux`)

## 1. Module Overview

`polyglot-webflux` is the reactive backend foundation of **PolyglotMesh**, a GraalVM-powered multi-language runtime sandbox platform. Built on **Spring Boot WebFlux** and **Project Reactor**, this module is engineered to provide high-throughput, non-blocking asynchronous REST APIs for code execution and system observability.

Running on **Oracle GraalVM JDK 21**, the module incorporates an architectural bridge designed to offload CPU-intensive, sandboxed polyglot language execution (Python, JavaScript) onto dedicated elastic worker threads while maintaining 100% non-blocking Netty event loops.

---

## 2. Developer Role & Assignment

- **Developer**: Meemansa
- **Role**: Java Development Associate L1 Intern
- **Branch**: `feature/backend-webflux`
- **Assigned Responsibilities**:
  - Initializing the Spring Boot WebFlux reactive project on GraalVM JDK 21.
  - Designing clean, scalable package structures following SOLID principles.
  - Implementing reactive health check and monitoring endpoints.
  - Establishing the reactive execution API contract (`POST /api/v1/execute`).
  - Designing a non-blocking bridge pattern for GraalVM Polyglot Engine integration.
  - Implementing automated reactive tests with JUnit 5, `WebTestClient`, and Reactor Test.

---

## 3. Technology Stack

| Technology | Version | Purpose |
| :--- | :--- | :--- |
| **Java / GraalVM** | `21.0.12 LTS` | Runtime environment with Polyglot capabilities |
| **Spring Boot** | `3.5.6` | Reactive web framework (`spring-boot-starter-webflux`) |
| **Embedded Server** | **Eclipse Netty** | Event-driven asynchronous, non-blocking network application framework |
| **Project Reactor** | `Core 3.7.x` | Reactive programming library implementing Reactive Streams |
| **Jakarta Validation** | `3.0.x` | Declarative payload validation annotations |
| **Spring Boot Actuator** | `3.5.6` | Operational health and readiness monitoring |
| **Testing** | JUnit 5, Mockito, `WebTestClient`, `StepVerifier` | Unit, integration, and reactive stream verification |
| **Build Tool** | **Apache Maven** `3.9.15` | Dependency management and build lifecycle |

---

## 4. Architecture & Reactive Concurrency Model

```
+-----------------------------------------------------------------------------------+
|                                 CLIENT / FRONTEND                                 |
|                       (React / Monaco Editor / Postman)                           |
+-----------------------------------------------------------------------------------+
                                       |
                                       | HTTP Request (Non-blocking I/O)
                                       v
+-----------------------------------------------------------------------------------+
|                             NETTY EVENT LOOP WORKERS                              |
|                          [reactor-http-epoll / nio]                               |
|                  (Handles 10,000+ concurrent network connections)                  |
+-----------------------------------------------------------------------------------+
                                       |
                   +-------------------+-------------------+
                   |                                       |
         GET /api/v1/health                       POST /api/v1/execute
                   |                                       |
                   v                                       v
        +----------------------+               +-----------------------+
        |   HealthController   |               |  ExecutionController  |
        +----------------------+               +-----------------------+
                   |                                       |
                   | Returns Mono<HealthResponse>          | Validates request
                   v                                       v
        +----------------------+               +-----------------------+
        | 200 OK (Instantaneous)|              |   ExecutionService    |
        +----------------------+               +-----------------------+
                                                           |
                                                           | subscribeOn(Schedulers.boundedElastic())
                                                           v
                                            +-----------------------------+
                                            |   DEDICATED BOUNDED WORKER   |
                                            |     [polyglot-worker-1..10]   |
                                            | (Offloads blocking GraalVM) |
                                            +-----------------------------+
                                                           |
                                                           | Synchronous invoke
                                                           v
                                            +-----------------------------+
                                            |   PolyglotExecutionService  |
                                            |  (Managed Spring Singleton)  |
                                            | Context: Python / JavaScript|
                                            +-----------------------------+
```

### Why Non-Blocking Matters (The Cardinal Rule of WebFlux)
In traditional Spring MVC (Tomcat), each incoming HTTP request is assigned a dedicated thread from a thread pool. When code blocks (e.g. waiting for code execution or database I/O), that thread sits idle. Under high concurrent load, the thread pool is exhausted, leading to request queuing and timeouts.

In **Spring WebFlux (Netty)**, a small, fixed number of event-loop threads (typically matching CPU core count) handle all incoming network traffic. **Never block a Netty event-loop thread.** If `.block()` is called on an event loop, the entire server stalls.

To safely execute synchronous GraalVM guest scripts, `ReactiveExecutionService` wraps execution in:
```java
Mono.fromCallable(() -> engine.execute(engineRequest))
    .subscribeOn(this.executionScheduler);
```
Where `executionScheduler` is a dedicated bounded elastic scheduler created with:
```java
Schedulers.newBoundedElastic(threadPoolSize, taskQueueCapacity, "polyglot-worker")
```
This isolates CPU-intensive GraalVM context compilation and evaluation to dedicated worker threads (`polyglot-worker-1..10`), preserving Netty event-loop threads (`reactor-http-nio-*`) for handling high-volume concurrent network I/O. Proper lifecycle management is ensured via `@PreDestroy` which cleanly disposes the scheduler on application shutdown.

---

## 5. Folder & Package Structure

```
polyglot-webflux/
├── pom.xml                                   # Maven build descriptor (Spring Boot 3.5.6)
├── README.md                                 # Module technical documentation
├── postman/
│   └── PolyglotMesh-WebFlux-API.postman_collection.json # Postman v2.1 test collection
└── src/
    ├── main/
    │   ├── java/com/polyglotmesh/webflux/
    │   │   ├── WebfluxApplication.java       # Spring Boot main entrypoint
    │   │   ├── config/
    │   │   │   ├── EngineConfig.java         # Managed GraalVM PolyglotExecutionService bean
│   │   │   │   ├── PolyglotEngineProperties.java # Bounded execution properties
    │   │   │   └── WebFluxConfig.java        # CORS and WebFlux configuration
    │   │   ├── controller/
    │   │   │   ├── HealthController.java     # GET /api/v1/health reactive controller
    │   │   │   ├── LanguageController.java   # GET /api/v1/languages supported runtimes
    │   │   │   └── ExecutionController.java  # POST /api/v1/execute & status controller
    │   │   ├── dto/
    │   │   │   ├── HealthResponse.java       # Health check DTO
    │   │   │   ├── LanguageInfoDto.java      # Language metadata and Monaco mapping
    │   │   │   ├── SupportedLanguagesResponse.java # GET /api/v1/languages payload
    │   │   │   ├── ExecutionRequestDto.java  # Validated execution request payload
    │   │   │   ├── ExecutionResponseDto.java # Execution outcome payload
    │   │   │   └── ErrorResponse.java        # Standardized API error payload
    │   │   ├── exception/
    │   │   │   ├── EngineUnavailableException.java
    │   │   │   ├── UnsupportedLanguageException.java
    │   │   │   └── GlobalExceptionHandler.java # Reactive @RestControllerAdvice
    │   │   └── service/
    │   │       ├── ExecutionService.java     # Reactive service interface
    │   │       ├── LanguageService.java      # Normalization and language catalog
    │   │       └── ReactiveExecutionService.java # Primary reactive execution service (bounded worker)
│   │   │       └── GraalVmExecutionBridgeService.java # Classpath fallback/diagnostic bridge
    │   └── resources/
    │       └── application.yml               # Reactive server and logging configuration
    └── test/
        └── java/com/polyglotmesh/webflux/
            ├── WebfluxApplicationTests.java  # Spring context loading test
            ├── controller/
            │   ├── HealthControllerTest.java # WebTestClient health & actuator tests
            │   ├── LanguageControllerTest.java # WebTestClient language endpoint tests
            │   └── ExecutionControllerTest.java # Validation & status tests
            ├── exception/
            │   └── GlobalExceptionHandlerTest.java # Exception handler unit tests
            ├── integration/
            │   ├── CorsIntegrationTest.java  # Preflight OPTIONS & cross-origin integration tests
            │   ├── JavaPythonInteropIntegrationTest.java # Zero-serialization HashMap interop tests
            │   └── SandboxSecurityIntegrationTest.java # Subprocess, native, FS, & network sandbox tests
            └── service/
                ├── LanguageServiceTest.java  # Normalization & alias unit tests
                ├── ReactiveExecutionServiceTest.java # Reactive execution & worker thread verification tests
                └── GraalVmExecutionBridgeServiceTest.java # StepVerifier reactive test
```

---

## 6. Detailed Class Explanations (For Technical Assessment)

### Entrypoint & Configuration
1. **`WebfluxApplication`**:
   Annotated with `@SpringBootApplication`. Boots the application context using `SpringApplication.run()` and launches the embedded Netty server on port 8080.
2. **`PolyglotEngineProperties`**:
   Annotated with `@ConfigurationProperties(prefix = "polyglot.engine")`. Centralizes bounded execution defaults (default timeout: 10,000 ms, min timeout: 100 ms, max timeout: 30,000 ms, max code length: 20,000 characters, threadPoolSize: 10, taskQueueCapacity: 100).
3. **`EngineConfig`**:
   Annotated with `@Configuration`. Declares a Spring-managed singleton `@Bean` for `com.polyglotmesh.service.PolyglotExecutionService`. Ensures proper engine lifecycle and single instance reuse across all reactive executions without recreating the GraalVM engine per request.
4. **`WebFluxConfig`**:
   Implements `WebFluxConfigurer`. Configures Cross-Origin Resource Sharing (CORS) to permit frontend requests from Vite/React (`http://localhost:5173`) and Next.js/React (`http://localhost:3000`).

### REST Controllers
4. **`HealthController`**:
   Exposes `GET /api/v1/health`. Returns `Mono<ResponseEntity<HealthResponse>>`. Demonstrates reactive non-blocking response streaming without thread pauses.
5. **`LanguageController`**:
   Exposes `GET /api/v1/languages`. Returns `Mono<ResponseEntity<SupportedLanguagesResponse>>`. Supplies the frontend with supported runtimes (Python, JavaScript), accepted aliases (`py`, `js`), Monaco editor IDs, and execution limit boundaries.
6. **`ExecutionController`**:
   Exposes `POST /api/v1/execute` and diagnostic `GET /api/v1/execute/status`. Validates payloads with Jakarta Bean Validation (`@Valid`) and passes requests to `ExecutionService`.

### Services & Concurrency Bridge
7. **`LanguageService`**:
   Manages language normalization and aliases at the API boundary. Converts incoming aliases (e.g. `py` -> `python`, `js` -> `javascript`) and maps canonical languages to internal GraalVM engine identifiers (`javascript` -> `js`). Strictly rejects unsupported languages (e.g. Ruby, Java).
8. **`ExecutionService`**:
   Defines the contract for non-blocking code execution (`Mono<ExecutionResponseDto> execute(ExecutionRequestDto requestDto)`).
9. **`ReactiveExecutionService`**:
   Annotated with `@Service` and `@Primary`. Implements `ExecutionService`. Handles non-blocking code execution by delegating blocking GraalVM engine calls to a dedicated bounded elastic scheduler (`polyglot-worker-1..10`, queue capacity: 100) via `Mono.fromCallable(...).subscribeOn(...)`. Normalizes input languages via `LanguageService`, constructs engine requests with validated bounds, and manages graceful scheduler disposal via `@PreDestroy`.
10. **`GraalVmExecutionBridgeService`**:
   Classpath fallback and diagnostic bridge. Detects whether `com.polyglotmesh.service.PolyglotExecutionService` exists on the classpath and provides status diagnostics for `GET /api/v1/execute/status`.

### DTOs & Validation
10. **`SupportedLanguagesResponse` & `LanguageInfoDto`**:
    Expose language catalog details, Monaco editor modes, and configured bounds to frontend clients.
11. **`ExecutionRequestDto`**:
    Validates incoming code snippets:
    - `@NotBlank` for language and code.
    - `@Pattern` restricting execution strictly to `python`, `py`, `javascript`, or `js`.
    - `@Size(max = 20000)` preventing payload memory overflow (20,000 characters ceiling).
    - `@Min(100)` and `@Max(30000)` validating execution timeout boundaries (100 ms to 30,000 ms).
12. **`ExecutionResponseDto`**:
    Standardized response containing `success`, `language`, `output`, `error`, and `executionTimeMs`.
13. **`HealthResponse`**:
    Contains `status` ("UP"), `application` ("PolyglotMesh"), `module` ("polyglot-webflux"), and server `timestamp`.

### Exception Handling
14. **`GlobalExceptionHandler`**:
    Annotated with `@RestControllerAdvice`. Translates reactive validation errors (`WebExchangeBindException`), malformed payloads (`ServerWebInputException`), missing engine errors (`EngineUnavailableException`), and unhandled exceptions into uniform, predictable `ErrorResponse` JSON objects containing `errorCode` and `success: false`.

---

## 7. Prerequisites & Environment

- **Operating System**: Windows 10/11 (or Linux/macOS)
- **JDK**: Oracle GraalVM JDK 21.0.12 LTS
  - Ensure `JAVA_HOME` points to your GraalVM installation:
    ```powershell
    $env:JAVA_HOME = "C:\Program Files\graalvm-jdk-21.0.12+7.1"
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
    ```
- **Maven**: Apache Maven 3.9.x
- **Git**: Configured with user credentials

---

## 8. Build & Test Instructions

### Build with Maven
Open terminal inside the repository root or `polyglot-webflux` directory:

```powershell
# Navigate to webflux directory
cd "E:\Infotact Project\PolyglotMesh\polyglot-webflux"

# Compile and run automated tests
mvn clean test

# Package into standalone executable JAR
mvn clean package
```

### Run the Application
```powershell
# Run with Spring Boot Maven plugin
mvn spring-boot:run

# Or run the packaged JAR directly
java -jar target/polyglot-webflux-0.0.1-SNAPSHOT.jar
```

The server binds to `http://127.0.0.1:8080`.

---

## 9. Eclipse IDE Import Instructions

1. Open **Eclipse IDE with Spring Tools (STS)**.
2. Select **File** -> **Import...**
3. Choose **Maven** -> **Existing Maven Projects** and click **Next**.
4. Browse to the root directory `E:\Infotact Project\PolyglotMesh\polyglot-webflux`.
5. Select `pom.xml` and click **Finish**.
6. Ensure Eclipse uses **Java 21**:
   - Right-click project -> **Properties** -> **Java Build Path** -> **Libraries**.
   - Verify `JRE System Library` is set to `GraalVM JDK 21`.
   - Under **Java Compiler**, ensure `Compiler compliance level` is set to `21`.
7. Right-click project -> **Run As** -> **Spring Boot App** or **JUnit Test**.

---

## 10. API Specification & Testing Guide

### 1. Health Check Endpoint
- **URL**: `GET http://localhost:8080/api/v1/health`
- **Headers**: `Accept: application/json`
- **Expected Status**: `200 OK`
- **Sample Response**:
```json
{
  "status": "UP",
  "application": "PolyglotMesh",
  "module": "polyglot-webflux",
  "timestamp": "2026-11-26T11:30:00.000000Z"
}
```

### 2. Spring Boot Actuator Health
- **URL**: `GET http://localhost:8080/actuator/health`
- **Expected Status**: `200 OK`
- **Sample Response**:
```json
{
  "status": "UP"
}
```

### 3. Supported Languages & Runtime Limits Endpoint (Week 2 Day 1)
- **URL**: `GET http://localhost:8080/api/v1/languages`
- **Headers**: `Accept: application/json`
- **Expected Status**: `200 OK`
- **Purpose**: Provides the frontend (React / Monaco Editor) with available runtime languages, accepted aliases, and execution boundaries.
- **Sample Response**:
```json
{
  "languages": [
    {
      "id": "python",
      "name": "Python",
      "aliases": ["python", "py"],
      "engineLanguage": "python",
      "monacoLanguage": "python",
      "version": "3.11 (GraalPy)"
    },
    {
      "id": "javascript",
      "name": "JavaScript",
      "aliases": ["javascript", "js"],
      "engineLanguage": "js",
      "monacoLanguage": "javascript",
      "version": "ES2023 (GraalJS)"
    }
  ],
  "defaultTimeoutMs": 10000,
  "minTimeoutMs": 100,
  "maxTimeoutMs": 30000,
  "maxCodeLength": 20000
}
```

### 4. Engine Integration Status Diagnostic
- **URL**: `GET http://localhost:8080/api/v1/execute/status`
- **Expected Status**: `200 OK`
- **Sample Response**:
```json
{
  "engineAvailable": true,
  "engineModule": "com.polyglotmesh:polyglot-engine:1.0.0-SNAPSHOT",
  "integrationState": "INTEGRATED",
  "supportedLanguages": ["python", "js"],
  "reactiveBridge": "Schedulers.newBoundedElastic (polyglot-worker)"
}
```

### 5. Code Execution Endpoint (Live Reactive Execution)
- **URL**: `POST http://localhost:8080/api/v1/execute`
- **Headers**: `Content-Type: application/json`
- **Validation Rules**:
  - `language`: Required, non-blank. Must match `python`, `py`, `javascript`, or `js` (case-insensitive).
  - `code`: Required, non-blank. Maximum length: **20,000 characters**.
  - `timeoutMs`: Optional (defaults to `10000`). Bounded between **100 ms** and **30,000 ms**.
- **Sample Request Payload (Python)**:
```json
{
  "language": "python",
  "code": "print('Hello PolyglotMesh')",
  "timeoutMs": 15000
}
```
- **Successful Response (Python)**:
```json
{
  "success": true,
  "language": "python",
  "output": "Hello PolyglotMesh\n",
  "error": null,
  "executionTimeMs": 142
}
```
- **Sample Request Payload (JavaScript)**:
```json
{
  "language": "javascript",
  "code": "console.log('Hello PolyglotMesh');",
  "timeoutMs": 5000
}
```
- **Successful Response (JavaScript)**:
```json
{
  "success": true,
  "language": "javascript",
  "output": "Hello PolyglotMesh\n",
  "error": null,
  "executionTimeMs": 36
}
```

### 6. Script Execution Failure & Timeout Examples (Week 2 Day 3)
When guest code fails inside the GraalVM sandbox (syntax errors, runtime exceptions, infinite loops, or security violations), the HTTP status remains **200 OK** because the sandbox successfully evaluated the request. The failure details are returned structured inside `ExecutionResponseDto`:

- **Infinite Loop / Timeout Enforcement**:
```json
{
  "success": false,
  "language": "python",
  "output": "",
  "error": "Execution timed out after 5000 ms",
  "executionTimeMs": 5012
}
```

- **Syntax Error with Line Number**:
```json
{
  "success": false,
  "language": "python",
  "output": "",
  "error": "SyntaxError: invalid syntax (line 1)",
  "executionTimeMs": 15
}
```

- **Runtime Exception (Without Leaking Host Stack Trace)**:
```json
{
  "success": false,
  "language": "python",
  "output": "",
  "error": "ZeroDivisionError: division by zero",
  "executionTimeMs": 18
}
```

- **JavaScript TypeError**:
```json
{
  "success": false,
  "language": "javascript",
  "output": "",
  "error": "TypeError: Cannot read property 'foo' of null",
  "executionTimeMs": 22
}
```

### 7. API Error & Validation Examples (GlobalExceptionHandler)
- **Request with Unsupported Language (`ruby` or `java`)**:
  - Status: `400 Bad Request`
  - Body:
```json
{
  "success": false,
  "status": 400,
  "errorCode": "VALIDATION_FAILED",
  "error": "Validation Failed",
  "message": "Request body contains invalid fields",
  "path": "/api/v1/execute",
  "details": ["language: Unsupported language. Currently supported languages: python, javascript (aliases: py, js)"]
}
```
- **Request with Empty Code**:
  - Status: `400 Bad Request`
  - Details: `["code: Code cannot be empty"]`
- **Request with Excessive Code (> 20,000 chars)**:
  - Status: `400 Bad Request`
  - Details: `["code: Code size exceeds maximum limit of 20000 characters"]`
- **Request with Out-of-Bounds Timeout (< 100 ms or > 30,000 ms)**:
  - Status: `400 Bad Request`
  - Details: `["timeoutMs: Timeout cannot exceed 30000 ms (30 seconds)"]`
- **Request with Malformed JSON Payload**:
  - Status: `400 Bad Request`
  - Error: `Bad Request`
  - ErrorCode: `MALFORMED_REQUEST`

---

## 11. GraalVM Integration Status & Team Coordination

### Current Integration Status: `INTEGRATED` (Week 2 Day 2)
The GraalVM execution engine (`com.polyglotmesh:polyglot-engine:1.0.0-SNAPSHOT`) was integrated into `polyglot-webflux` via standard Maven coordinates.
- **Managed Lifecycle**: `EngineConfig` exposes `PolyglotExecutionService` as a singleton bean.
- **Dedicated Concurrency**: `ReactiveExecutionService` delegates execution to a bounded worker scheduler (`polyglot-worker-1..10`, queue capacity: 100), ensuring Netty event loops are never blocked.
- **Supported Guest Runtimes**: Python (`GraalPy 24.1.0`) and JavaScript (`GraalJS 24.1.0`).
- **Engine Execution**: Both Python scripts (`print(...)`) and JavaScript scripts (`console.log(...)`) execute live with output capture, status reporting, and timeout watchdog support.

---

## 12. Frontend Integration Readiness & Sandbox Verification (Week 2 Day 4)

### Cross-Origin Resource Sharing (CORS) Configuration
To allow seamless integration with the frontend team (React / Monaco Editor on Vite and Next.js):
- **Filter-Chain CORS**: `WebFluxConfig` provides a `@Bean CorsWebFilter` using `UrlBasedCorsConfigurationSource`, guaranteeing that preflight `OPTIONS` requests are handled early in the reactive filter pipeline.
- **Permitted Origins**:
  - `http://localhost:3000` (Create React App / Next.js)
  - `http://localhost:5173` (Vite default)
  - `http://127.0.0.1:3000` (Local loopback)
  - `http://127.0.0.1:5173` (Local loopback)
- **Permitted Methods**: `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`, `HEAD`
- **Permitted Headers**: `Content-Type`, `Accept`, `Authorization`, `Origin`, `X-Requested-With`, `*`
- **Preflight Max Age**: `3600` seconds (1 hour caching for browser preflight results).

### Official Week 2 Sandbox Requirements & Verification

| Requirement | Engine Implementation | Verification Status | Verification Result |
| :--- | :--- | :--- | :--- |
| **Subprocess Execution** | `Context.newBuilder().allowCreateProcess(false)` | **VERIFIED** | Python `subprocess.run()` is rejected with `PermissionError` / `Operation not permitted`. |
| **Native C Extensions** | `Context.newBuilder().allowNativeAccess(false)` | **VERIFIED** | Python `import ctypes` is rejected with `ImportError: Cannot run any C extensions`. |
| **Thread Spawning** | `Context.newBuilder().allowCreateThread(false)` | **VERIFIED** | Guest language background threads cannot be spawned. |
| **Filesystem Access** | Engine default context restrictions | **VERIFIED** | Attempting to write files (`open('...', 'w')`) fails with `[Errno 1] Operation not permitted`. Host disk remains untouched. |
| **Network Sockets** | Engine default context restrictions | **DOCUMENTED GAP** | Sockets do not connect to host services, but `allowIO(IOAccess.NONE)` is not explicitly declared in `PolyglotExecutionService.java`. Recommended to coordinate with engine developer (Aakash) to add explicit `IOAccess.NONE` to eliminate socket initialization overhead. |

---

## 13. Java-Python Interoperability, Postman Collection & Mid-Assessment Guide (Week 2 Day 5)

### Java-Python Zero-Serialization `HashMap` Interoperability
The `polyglot-engine` (`PolyglotExecutionService.executeWithData`) exposes `executeWithData(language, code, dataBindings, timeoutMs)` using GraalVM `.allowHostAccess(HostAccess.ALL)` and binding the live Java `Map<String, Object>` directly into the Python guest scope as `contextData`.

In `polyglot-webflux`:
1. **`ReactiveExecutionService.executeWithData(...)`**: Passes a Java `HashMap<String, Object>` reference directly into `engine.executeWithData(...)` on the bounded `polyglot-worker-*` scheduler. Python reads and mutates the exact Java `HashMap` in JVM heap memory without any intermediate JSON serialization step.
2. **Optional `contextData` API Support (`POST /api/v1/execute`)**: `ExecutionRequestDto` accepts an optional `contextData` map. When omitted, `ExecutionResponseDto` omits `contextData` via `@JsonInclude(Include.NON_NULL)` to keep the standard response contract unchanged. When provided, `ReactiveExecutionService` passes the map to `executeWithData` and returns the mutated map in `contextData`.

Verified by [JavaPythonInteropIntegrationTest.java](src/test/java/com/polyglotmesh/webflux/integration/JavaPythonInteropIntegrationTest.java) (`assertSame(pricingContext, response.getContextData())`).

### Frontend Team Coordination Note
During cross-branch inspection of `origin/develop` (`polyglotmesh-frontend/src/App.jsx`), the frontend currently posts to `http://localhost:8080/api/execute` with language `'js'` / `'python'`.
- While language alias `'js'` is already normalized cleanly by `LanguageService`, the frontend `fetch` URL must be aligned to **`http://127.0.0.1:8080/api/v1/execute`** (or `http://localhost:8080/api/v1/execute`) and can optionally retrieve limits/Monaco IDs from `GET /api/v1/languages`.

### Postman Collection
Import [PolyglotMesh-WebFlux-API.postman_collection.json](postman/PolyglotMesh-WebFlux-API.postman_collection.json) into **Postman**:
- Default variable: `baseUrl = http://127.0.0.1:8080`
- Includes automated Postman test scripts (`pm.test(...)`) across 5 folders:
  1. Health & Engine Status (`/api/v1/health`, `/actuator/health`, `/api/v1/execute/status`)
  2. Languages & Limits (`/api/v1/languages`)
  3. Live Code Execution (Python, `py`, JavaScript, `js`)
  4. Mid-Assessment Demonstrations (`contextData` HashMap Interop, Python/JS Infinite Loop Timeouts, Syntax Error, Runtime `ZeroDivisionError`, Sandbox Filesystem Block)
  5. API Validation & Error Handling (`400 Bad Request` cases)

### Mid-Assessment Live Demonstration Steps
1. **Start Backend**: Run `mvn spring-boot:run` in `polyglot-webflux/` (server binds to `127.0.0.1:8080`).
2. **Verify Health & Engine Link**: `GET /api/v1/health`, `GET /api/v1/execute/status` (`integrationState: "INTEGRATED"`), `GET /api/v1/languages`.
3. **Demonstrate Python & JS Execution**: `POST /api/v1/execute` with `python` and `javascript`.
4. **Demonstrate Java `HashMap` <-> Python Interop**: Run `JavaPythonInteropIntegrationTest` (`mvn test -Dtest=JavaPythonInteropIntegrationTest`) and `Demo 1` in Postman.
5. **Demonstrate Infinite-Loop Watchdog**: Run `Demo 2` / `Demo 3` (`while True: pass` with `timeoutMs: 1000`) -> forcefully aborted cleanly (`Execution timed out after 1000 ms`), followed by `GET /api/v1/health` showing backend remains responsive (`UP`).
6. **Demonstrate Error & Sandbox Handling**: Run `Demo 4` (`SyntaxError`), `Demo 5` (`ZeroDivisionError`), `Demo 6` (filesystem write blocked with `[Errno 1] Operation not permitted`), and invalid requests (`400 Bad Request` with `VALIDATION_FAILED` / `MALFORMED_REQUEST`).

---

## 14. Week 3 Day 1 — Startup Metrics & Benchmark API Preparation (8 December 2026)

### Startup Metrics API (`GET /api/v1/metrics/startup` and `GET /api/metrics/startup`)
- Implemented via `StartupMetricsService`, `RuntimeMetricsProvider`, `StartupMetricsResponse`, and `MetricsController`.
- Clearly separates **one-time startup readiness measurements** (`startupDurationMs` from Spring `ApplicationReadyEvent.getTimeTaken()`, and `processToReadyMs` captured once at readiness) from **live runtime uptime** (`uptimeMs` queried via `ManagementFactory.getRuntimeMXBean().getUptime()` when supported, with safe fallback for restricted native runtimes).
- Exposes runtime identification (`runtimeMode`: `JVM` / `NATIVE_IMAGE`, `runtimeId`, `jvmName`, `jvmVendor`, `javaVersion`, `ready`, `readyTimestamp`, `timestamp`) without fabricating any timing metrics.

### Benchmark API Preparation & Upstream Blocker (`POST /api/v1/benchmark`, `POST /api/benchmark`, `GET /api/v1/benchmark/status`)
- **Upstream Integration Blocker:** Inspection of `origin/develop` (`87095e1`) confirms that `BenchmarkResponse`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkResult`, `ConcurrentBenchmarkService`, and `StartupMetricsService` currently exist only on unmerged `origin/feature/backend-graalvm` (`fb66ef7`) and are not yet part of `polyglot-engine` on `develop`.
- **Non-Duplicating Reactive Bridge:** `EngineConfig` registers `BenchmarkEngineGateway` (`ReflectiveBenchmarkEngineGateway`) and a dedicated bounded scheduler (`polyglotBenchmarkScheduler` using `polyglot-benchmark-worker-*` threads). `ReactiveBenchmarkService` wraps blocking benchmark calls in `Mono.fromCallable(...).subscribeOn(benchmarkScheduler)`.
- **Current Runtime Behavior:** `GET /api/v1/benchmark/status` accurately reports `"integrationState": "PENDING_MERGE"`, and `POST /api/v1/benchmark` / `POST /api/benchmark` validates inputs (`400 Bad Request` on invalid language/blank code) and returns `503 Service Unavailable` (`ENGINE_UNAVAILABLE`) until `PolyglotBenchmarkService` is merged into `develop` — automatically activating once `polyglot-engine` exposes the class.

---

## 15. Week 3 Day 2 — Non-Blocking Threading & Concurrency API (9 December 2026)

### Non-Blocking Threading Audit & Java 21 Virtual Threads
- **Spring Virtual Threads vs. Reactor Scheduling:** `spring.threads.virtual.enabled: true` is configured in `application.yml`, enabling Java 21 virtual threads for Spring task execution. However, Netty event loops (`reactor-http-nio-*`) remain non-blocking platform threads, and enabling virtual threads on Spring Boot causes Reactor's global `Schedulers.boundedElastic()` to use virtual threads — which triggers Truffle's experimental virtual-thread warning inside `Context.err` for GraalVM 24.1.0.
- **Dedicated Bounded Platform Pools:** All blocking GraalVM execution and benchmark services (`ReactiveExecutionService`, `ReactiveBenchmarkService`, `GraalVmExecutionBridgeService`) explicitly isolate blocking work onto dedicated bounded schedulers (`polyglot-worker-*`, `polyglot-benchmark-worker-*`, `polyglot-bridge-worker-*`) and enforce `ReactorThreadGuard.assertOffloadedFromNonBlockingThread(...)`.

### Concurrency Benchmark Endpoint (`POST /api/v1/benchmark/concurrency` & `POST /api/benchmark/concurrency`)
- **Gateway Integration + Reactive Fallback:** `EngineConfig` registers `ConcurrentBenchmarkGateway` (`ReflectiveConcurrentBenchmarkGateway`), wired to invoke `ConcurrentBenchmarkService.runConcurrencyTest(tasks)` when merged into `develop`. While `ConcurrentBenchmarkService` remains unmerged on `feature/backend-graalvm` (`6e3f7a9` on `develop` contains only compiled `.class` updates), `ReactiveBenchmarkService` executes `tasks` mixed Python and JavaScript workloads in parallel across `ExecutionService` using `Flux.range(1, tasks).flatMap(..., maxConcurrency)` (`executionSource: "WEBFLUX_BOUNDED_EXECUTOR"`).
- **Resource Limits & Validation:**
  - `tasks` defaults to `10` and is strictly bounded between `min-concurrency-tasks: 1` and `max-concurrency-tasks: 50` (invalid values return `400 Bad Request`).
  - Active concurrent benchmark runs are guarded by a `Semaphore` (`max-concurrent-benchmarks: 2`), returning `429 Too Many Requests` (`EXECUTION_CAPACITY_EXCEEDED`) under saturation.
  - Per-task timeout (`concurrency-task-timeout-ms: 25000`) accommodates cold parallel GraalPy initialization within the 30-second ceiling.
- **Measured 10-Task Parallel Results (Live Packaged JAR, 9 Dec 2026):**
  - **Cold JVM (`tasks=10`, 5 Python + 5 JS):** `successfulRequests = 10/10`, `failedRequests = 0`, `totalWallClockTimeMs = 15486`, `averageLatencyMs = 9600.6`, `requestsPerSecond = 0.6`
  - **Warm JVM (`tasks=10`, 5 Python + 5 JS):** `successfulRequests = 10/10`, `failedRequests = 0`, `totalWallClockTimeMs = 1544`, `averageLatencyMs = 719.2`, `requestsPerSecond = 6.5`

---

## 16. Week 4 Day 3 — Reactive MongoDB Product Model & Seed Dataset (10 December 2026)

### Reactive MongoDB Configuration
- Added `spring-boot-starter-data-mongodb-reactive` (non-blocking `ReactiveMongoRepository`, without blocking `MongoRepository` or JPA) to `pom.xml`.
- Configured `spring.data.mongodb.uri: ${MONGODB_URI:mongodb://localhost:27017/polyglotmesh}` in `application.yml` targeting the `polyglotmesh` database (`products` collection).

### Product Model, Idempotent Startup Seeder & Preview API (`GET /api/data/products`, `GET /api/v1/data/products`)
- **`ProductDocument` (`products` collection):** Stores `id`, `product`, `price`, `demand`, and `sales`.
- **`ProductRepository` & `ProductService`:** Extends `ReactiveMongoRepository<ProductDocument, String>` with deterministic ID ordering (`findAllByOrderByIdAsc()`).
- **`DataSeeder`:** Reactive `ApplicationRunner` that checks `productRepository.count()` on startup and inserts five **illustrative demonstration products** only when the collection is empty, avoiding duplicates across restarts:

| ID | Product | Price (Demo) | Demand Factor (Demo) | Sales (Demo) |
| :--- | :--- | :---: | :---: | :---: |
| `prod-101` | Cloud Compute Plan | `1200.0` | `1.45` | `320` |
| `prod-102` | Enterprise License | `850.0` | `1.30` | `540` |
| `prod-103` | Analytics Add-on | `400.0` | `1.15` | `410` |
| `prod-104` | Managed Vector Store | `600.0` | `1.60` | `275` |
| `prod-105` | Edge API Gateway | `300.0` | `1.10` | `780` |

> **Note:** All five seeded records above are synthetic demonstration data created solely for polyglot preview and data-binding verification.

---

## 17. Week 3 Day 3 — Spring Boot AOT & Native Image Hints (11 December 2026)

### Maven Native Build Tools Configuration (`pom.xml`)
- Declared `org.graalvm.buildtools:native-maven-plugin` (`0.10.6` managed by `spring-boot-starter-parent:3.5.6`) and `<start-class>com.polyglotmesh.webflux.WebfluxApplication</start-class>` in `polyglot-webflux/pom.xml`.
- Configured the `native` profile with `imageName=polyglot-webflux`, `mainClass=com.polyglotmesh.webflux.WebfluxApplication`, and memory-bounded GraalVM arguments suitable for 8 GB systems (`-Ob`, `--parallelism=2`, `-J-Xmx4g`, `--no-fallback`, `-H:+ReportExceptionStackTraces`).

### Narrow Runtime & DTO Reflection Hints (`NativeRuntimeHintsConfig`)
- **`@RegisterReflectionForBinding`:** Explicitly registers all WebFlux request/response DTOs (`ExecutionRequestDto`, `ExecutionResponseDto`, `BenchmarkRequestDto`, `BenchmarkResponseDto`, `ConcurrentBenchmarkResponseDto`, `StartupMetricsResponse`, `HealthResponse`, `LanguageInfoDto`, `SupportedLanguagesResponse`, `ErrorResponse`), `ProductDocument`, and core engine models (`ExecutionRequest`, `ExecutionResponse`).
- **`PolyglotRuntimeHints` (`RuntimeHintsRegistrar`):**
  - Registers constructor and public-method invocation hints for `com.polyglotmesh.service.PolyglotExecutionService` (`INVOKE_PUBLIC_CONSTRUCTORS`, `INVOKE_PUBLIC_METHODS`), avoiding broad declared-field/method reflection.
  - Conditionally registers optional `feature/backend-graalvm` engine models (`BenchmarkResponse`, `ConcurrentBenchmarkResult`, `StartupMetrics`, `ProductRecord`) and services (`PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, `StartupMetricsService`, `ProductDataBindingService`) via `registerTypeIfPresent` so AOT builds succeed on `develop` and automatically activate post-merge.
- **Metadata Audit (`origin/feature/backend-graalvm`):** Audited `polyglot-engine/src/main/resources/META-INF/native-image/*`. Reused only verified narrow `ACCESS` field hints (`org.graalvm.polyglot.io.IOHelper`, `org.graalvm.polyglot.management.Management`) plus Polyglot/Truffle service-provider resource patterns (`META-INF/services/org.graalvm.polyglot.*`, `META-INF/services/com.oracle.truffle.*`, `META-INF/graalvm/*`), excluding agent-captured broad JDK JMX/security/BouncyCastle classes and duplicated `Frozen*.bin` lists.

### Verification Commands
```powershell
mvn -f "polyglot-webflux/pom.xml" clean -Pnative prepare-package -DskipTests
mvn -f "polyglot-webflux/pom.xml" test
```

---

## 18. Upstream Integration (`origin/develop`) & Live Benchmark APIs (Week 3 Completion)

Following merge of `origin/develop` (`047a1b1`, PR #5 from `feature/backend-graalvm`) into `feature/backend-webflux`:
- **Direct Spring Beans (`EngineConfig`):** Registered Aakash Verma's `PolyglotExecutionService`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, and `com.polyglotmesh.service.StartupMetricsService` directly as Spring-managed beans alongside bounded schedulers (`polyglot-worker-*`, `polyglot-benchmark-worker-*`).
- **Benchmark Endpoints:**
  - `POST /api/benchmark` & `/api/v1/benchmark`: Wraps synchronous `PolyglotBenchmarkService.benchmark(...)` inside `Mono.fromCallable(...).subscribeOn(polyglotBenchmarkScheduler)`.
  - `POST /api/benchmark/concurrency?tasks=10` & `/api/v1/benchmark/concurrency`: Calls `ConcurrentBenchmarkService.runConcurrencyTest(tasks)` (`tasks` bounded `1..50`, max 2 concurrent runs via `Semaphore`, lazy runtime warmup to prevent cold virtual-thread timeout).
  - `GET /api/benchmark/status` & `/api/v1/benchmark/status`: Reports `"integrationState": "INTEGRATED"`, `"sourceBranch": "develop"`, and notes that `mockRestTimeMs` is a simulated REST + JSON baseline.
- **Startup Metrics (`GET /api/metrics/startup` & `/api/v1/metrics/startup`):** Combines Spring `ApplicationReadyEvent` (`startupDurationMs`, `processToReadyMs`) and `ManagementFactory.getRuntimeMXBean().getUptime()` (`uptimeMs`) with engine startup telemetry (`firstExecutionTimeMs`, `engineTotalStartupTimeMs`).

### Live Measured JVM Verification Results (Packaged JAR, 14 Dec 2026)

| Metric / Endpoint | Measured Result | Notes |
| :--- | :--- | :--- |
| **Cold JVM Startup (`Server #1`, port `18081`)** | `startupDurationMs = 9377 ms`, `processToReadyMs = 10846 ms`, External `ready=true` wall time = `11956 ms` | Includes MongoDB client init, `DataSeeder`, and GraalVM engine bean init |
| **Warm Host JVM Startup (`Server #2`, port `18082`)** | `startupDurationMs = 9495 ms`, `processToReadyMs = 10928 ms`, External `ready=true` wall time = `11398 ms` | Measured after process restart |
| **`POST /api/execute` (Cold Python, `timeoutMs=25000`)** | `success = true`, `executionTimeMs = 14907 ms`, output `PY_COLD_OK:30` | Cold first-ever GraalPy load exceeds default `10000 ms` timeout (`11490 ms` observed without buffer) |
| **`POST /api/execute` (Warm Python, default `10000 ms`)** | `success = true`, `executionTimeMs = 1158 ms`, output `PY_WARM_OK:30` | Warm Truffle runtime |
| **`POST /api/v1/execute` (JavaScript, cold first-run)** | `success = true`, `executionTimeMs = 1561 ms`, output `JS_OK:30` | GraalJS initializes ~10x faster than GraalPy |
| **`POST /api/execute` (Timeout Infinite Loop, `1000 ms`)** | `success = false`, `executionTimeMs = 1034 ms`, `Execution timed out after 1000 ms` | Watchdog cancelled execution cleanly; subsequent `GET /api/health` returned `UP` |
| **`POST /api/benchmark` (Python warm)** | `polyglotTimeMs = 725`, `mockRestTimeMs = 747`, `speedupRatio = 1.0`, `latencySavedMs = 22` | Actual engine benchmark vs simulated REST baseline |
| **`POST /api/v1/benchmark` (JavaScript warm)** | `polyglotTimeMs = 177`, `mockRestTimeMs = 198`, `speedupRatio = 1.1`, `latencySavedMs = 21` | Actual engine benchmark vs simulated REST baseline |
| **`POST /api/benchmark/concurrency?tasks=10`** | `totalRequests = 10`, `successfulRequests = 10`, `failedRequests = 0`, `totalWallClockTimeMs = 1577 ms`, `averageLatencyMs = 787.4 ms`, `requestsPerSecond = 6.3` | Executed via `ENGINE_CONCURRENT_BENCHMARK_SERVICE` (`VirtualThreadPerTaskExecutor`) |
| **`GET /api/metrics/startup` (Post-Execution)** | `firstExecutionTimeMs = 14907 ms`, `engineTotalStartupTimeMs = 23319 ms` | Distinct from live `uptimeMs` |

---

## 19. GraalVM Native Image Compilation & Hardware Blocker Report (Week 3 Day 4)

- **Verified Toolchain (Windows 11 x64):** Oracle GraalVM JDK `21.0.12+7.1` (`native-image 21.0.12`), Apache Maven `3.9.15`, Visual Studio Build Tools 2022 (`MSVC 14.44.35207` `cl.exe` + `link.exe`).
- **Spring Boot AOT Verification (`mvn -o clean -Pnative prepare-package -DskipTests`):** **PASSED** (`43.617 s`), scanning 50 main sources + 2 Reactive MongoDB repositories and emitting `reflect-config.json` with all Week 1–4 DTOs/documents.
- **Native Image Compilation Status (`native:compile` — NOT GENERATED / MEMORY-BLOCKED):**
  1. **Dual-Language Build (`-Pnative-full`: GraalPy + GraalJS + WebFlux + MongoDB):** Stalled in `[2/8] Performing analysis...` past 17 minutes (`4,127 CPU-s`; resident working set dropped from `3,461 MB` to `258 MB` under Windows swap contention inside `-J-Xmx4g` on a **7.33 GB physical RAM** host).
  2. **JavaScript-Only Native Profile (`-Pnative`: excludes `org.graalvm.polyglot:python`, keeping GraalJS + WebFlux + MongoDB):** Completed resource scanning (`74,267+` entries), then saturated `[2/8] Performing analysis...` (`8,731.95 CPU-s`, working set `2.8–3.68 GB`) due to Serial GC heap exhaustion against the `3.56 GB` (`-J-Xmx4g`) ceiling.
- **Profile Separation (`pom.xml`):**
  - `jvm-python` (`activeByDefault: true`): Working JVM runtime & tests with **full Python + JavaScript**.
  - `native`: JavaScript-only native profile (`excludes python`, `-J-Xmx4g`) aligned with `polyglot-engine`'s JS-only native profile.
  - `native-full`: Full dual-language (**Python + JavaScript**) native build profile (`-J-Xmx8g`, `--parallelism=4`) preserved for **16 GB+ RAM systems**.
- **Blocker Classification:** **Host RAM Ceiling (Environment Limitation)** — Spring Boot AOT passed, but no native executable (`polyglot-webflux.exe` / `polyglot-webflux-full.exe`) could be generated on `7.33 GB` RAM. On a **16 GB+ RAM** machine with Visual Studio 2022 C++ Build Tools:
```cmd
call "C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\VC\Auxiliary\Build\vcvars64.bat"
cd polyglot-webflux

REM Option A: JavaScript-only native executable
mvn -Pnative clean prepare-package native:compile -DskipTests
target\polyglot-webflux.exe

REM Option B: Full Python + JavaScript native executable (16 GB+ RAM recommended)
mvn -Pnative-full clean prepare-package native:compile -DskipTests
target\polyglot-webflux-full.exe
```

---

## 20. Week 4 — Reactive MongoDB Script CRUD & Zero-Serialization Data Binding

### Script CRUD APIs (`scripts` Collection)
- **Model & Repository:** `ScriptDocument` (`id`, `name`, `language`, `code`, `createdAt`, `updatedAt`) & `ScriptRepository extends ReactiveMongoRepository<ScriptDocument, String>` (`findAllByOrderByUpdatedAtDesc()`).
- **Endpoints (`/api/scripts` & `/api/v1/scripts`):**
  - `POST /api/scripts` -> `201 Created` (sets millisecond-truncated `Instant` timestamps `createdAt` & `updatedAt`)
  - `GET /api/scripts` -> `200 OK` (sorted newest-first by `updatedAt`)
  - `GET /api/scripts/{id}` -> `200 OK` or `404 Not Found` (`RESOURCE_NOT_FOUND`)
  - `PUT /api/scripts/{id}` -> `200 OK` (preserves original `createdAt`, refreshes `updatedAt`)
  - `DELETE /api/scripts/{id}` -> `204 No Content` or `404 Not Found`
- **Restart Persistence Proof:** Saved script `6b20185840c278a7e80da2e1` on Server #1 (`18081`), stopped Server #1, launched fresh Server #2 (`18082`), reloaded identical script (`HTTP 200`), confirmed `products` count remained `5` (idempotent `DataSeeder`), updated while preserving `createdAt`, deleted (`204`), and verified subsequent `GET` returned `404`.

### Zero-Serialization Product Data Binding (`POST /api/data/execute` & `/api/v1/data/execute`)
1. Validates `DataExecutionRequest` (`productId`, `language`, `code`, optional `timeoutMs`).
2. Loads `ProductDocument` reactively from MongoDB `products` (`404 RESOURCE_NOT_FOUND` if absent).
3. Builds a mutable Java `LinkedHashMap<String, Object>` (`id`, `product`, `basePrice`, `demandFactor`, `sales`) directly in JVM heap memory — zero JSON stringification between Java and guest runtime.
4. Passes map directly into `ExecutionService.executeWithData(...)` -> `PolyglotExecutionService.executeWithData(...)` on `polyglot-worker-*`.
5. Returns `DataExecutionResponse` (`execution` summary + live `mutatedData` map).
   - **Live Python Proof (`prod-101`):** Computed `adjustedPrice = 1740.0` (`Cloud Compute Plan`) mutated directly inside `mutatedData`.
   - **Live JavaScript Proof (`prod-102`):** Computed `discountedPrice = 765.0` (`Enterprise License`) mutated directly inside `mutatedData`.

---

## 21. CORS, Security & Frontend Coordination Notes

- **CORS Verification (`OPTIONS` Preflight):** Both `http://localhost:5173` and `http://localhost:3000` return `200 OK` with exact `Access-Control-Allow-Origin` headers across `/api/scripts` and `/api/data/execute`.
- **Sandbox Security Verification:** Live JVM requests confirmed Python file writes (`PermissionError: Operation not permitted`) and socket connections (`socket was excluded`) are blocked without host filesystem/network compromise.
- **Known Limitations / Team Gaps:**
  1. **Native Binary (`polyglot-webflux.exe`):** Blocked on 8 GB / 7.33 GB RAM host during GraalVM static analysis; requires 16 GB+ host for full WebFlux+MongoDB+GraalJS+Truffle native build.
  2. **Cold GraalPy Latency (~11–15s on first JVM execution):** First Python execution after JVM startup exceeds the default `10000 ms` timeout; callers (like `polyglotmesh-frontend/src/App.jsx` with `timeoutMs: 25000`, and Postman collection examples) should pass `timeoutMs: 25000` on cold first-run requests or warm Python after boot.
  3. **Frontend Integration (`polyglotmesh-frontend/src/App.jsx`):** Frontend still uses `localStorage`, hardcoded `MOCK_MONGO_PRODUCTS`, and simulated `+ 16 ms` REST comparison metrics. See [Frontend Integration Guide](docs/FRONTEND_INTEGRATION_GUIDE.md).

---

## 22. Extended Documentation Deliverables

- [Frontend Integration Contract](docs/FRONTEND_INTEGRATION_GUIDE.md)
- [MongoDB & GraalVM Native Image Guide](docs/MONGODB_AND_NATIVE_GUIDE.md)
- [Final Review Prep, Weekly Write-Ups & Viva Q&A](docs/FINAL_PROJECT_REVIEW_PREP.md)
- [Complete Postman Collection (Week 1–4)](postman/PolyglotMesh-WebFlux-API.postman_collection.json)
