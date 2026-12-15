# PolyglotMesh — Final Review Preparation & Backend Contribution Package

**Intern:** Meemansa Sakhla (Java Development Intern, Infotact Solutions)  
**Branch:** `feature/backend-webflux` (PR Target: `develop`)  
**Module:** `polyglot-webflux` (`Spring Boot 3.5.6`, `WebFlux`, `Project Reactor`, `Reactive MongoDB`, `Oracle GraalVM JDK 21.0.12`)

---

## 1. Week 3 Weekly Write-Up (8 Dec – 12 Dec 2026 + Upstream Integration)

**Objective:** Expose performance benchmarking, parallel concurrency telemetry, startup vs. runtime uptime observability, and Spring Boot 3 AOT/Native Image compilation support on top of the non-blocking WebFlux architecture without duplicating teammate Aakash Verma's GraalVM engine logic.

**Key Engineering Accomplishments:**
1. **Upstream Merge & Engine Integration (`EngineConfig`):** Safely backed up local branch history and merged `origin/develop` (`047a1b1`, PR #5), wiring `PolyglotExecutionService`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, and engine `StartupMetricsService` cleanly as Spring-managed beans alongside bounded schedulers (`polyglot-worker-*`, `polyglot-benchmark-worker-*`). Added an atomic first-run warmup guard (`ensureRuntimesInitializedOnce`) in `DirectConcurrentBenchmarkGateway` so parallel virtual threads inside `ConcurrentBenchmarkService` do not trip its fixed 10-second task timeout during cold Truffle initialization.
2. **Non-Blocking Threading Audit & Virtual Threads Analysis:** Verified `ReactorThreadGuard` enforcement on all execution and benchmark worker paths so blocking GraalVM guest runs never touch Netty event-loop threads (`reactor-http-nio-*`). Configured Java 21 virtual threads (`spring.threads.virtual.enabled: true`) while preserving dedicated platform `Schedulers.newBoundedElastic` pools for GraalVM polyglot worker tasks to avoid experimental Truffle virtual-thread warnings.
3. **Benchmark & Concurrency REST APIs:** Implemented dual-mapped `/api/benchmark` (`/api/v1/benchmark`), `/api/benchmark/concurrency?tasks=10`, and `/api/benchmark/status`. Bounded `tasks` strictly to `1..50` and protected the server against overload with a 2-permit `Semaphore` (`429 Too Many Requests` when saturated). Verified live 10/10 parallel mixed Python/JavaScript executions in `1,577 ms` wall-clock time (`6.3 req/s`).
4. **Startup & Uptime Observability (`GET /api/metrics/startup`):** Explicitly separated one-time boot metrics (`startupDurationMs` from `ApplicationReadyEvent` and `processToReadyMs`) from live dynamic uptime (`ManagementFactory.getRuntimeMXBean().getUptime()`) and post-execution engine telemetry (`firstExecutionTimeMs`, `engineTotalStartupTimeMs`).
5. **Spring Boot AOT & Native Image Configuration:** Added `native-maven-plugin` (`0.10.6`), configured `NativeRuntimeHintsConfig` with narrow `@RegisterReflectionForBinding` DTO/document hints and targeted `RuntimeHintsRegistrar` rules (reusing compatible polyglot SPI resources and `IOHelper`/`Management` field hints without opening broad JDK reflection). Verified `clean -Pnative prepare-package` AOT generation (`43.6 s`). Investigated and documented the **7.33 GB RAM host hardware ceiling** encountered during full `native:compile` static analysis (`8,731.95 CPU-s` Serial GC cap at `3.56 GB`).

---

## 2. Week 4 Weekly Write-Up (13 Dec – 14 Dec 2026 Completion Session)

**Objective:** Persist polyglot user scripts and enterprise product datasets reactively in MongoDB, build non-blocking CRUD and zero-serialization product data binding REST APIs, and verify end-to-end compatibility across packaged JVM restarts and React CORS contracts.

**Key Engineering Accomplishments:**
1. **Reactive MongoDB Architecture (`polyglotmesh`):** Configured `spring-boot-starter-data-mongodb-reactive` with `${MONGODB_URI:mongodb://localhost:27017/polyglotmesh}` (zero blocking `MongoRepository`, JPA, or Hibernate).
2. **Reactive Script CRUD (`scripts` collection):** Built `ScriptDocument`, `ScriptRepository` (`findAllByOrderByUpdatedAtDesc()`), `ScriptRequestDto`, `ScriptService` (automatic millisecond-truncated `Instant` timestamps and `createdAt` preservation on update), and `ScriptController` (`/api/scripts` + `/api/v1/scripts`) returning `201 Created`, `200 OK`, `204 No Content`, and structured `404 RESOURCE_NOT_FOUND` JSON errors.
3. **Product Model & Idempotent Demonstration Dataset (`products` collection):** Built `ProductDocument`, `ProductRepository`, `ProductService`, and `DataSeeder` (`ApplicationRunner`) inserting 5 illustrative demo products (`Cloud Compute Plan`, `Enterprise License`, `Analytics Add-on`, `Managed Vector Store`, `Edge API Gateway`) only when `count() == 0`. Fixed a live startup resilience bug discovered during offline verification by placing `.timeout(Duration.ofSeconds(3))` upstream of `.onErrorResume(...)` so unreachable MongoDB instances never crash application boot.
4. **Zero-Serialization MongoDB -> Java -> Python/JS Binding (`POST /api/data/execute`):** Implemented `DataExecutionRequest`, `DataExecutionResponse` (`execution` + `mutatedData`), and `ProductDataBindingService`, retrieving products reactively from MongoDB, wrapping `id`, `product`, `basePrice`, `demandFactor`, and `sales` into a shared Java `LinkedHashMap`, and invoking GraalVM `executeWithData` without intermediate JSON serialization while maintaining sandbox filesystem and network denial.
5. **Live End-to-End Verification & Postman Suite:** Confirmed live script persistence across full packaged JAR process restarts (`18081` -> `18082`), zero seed duplication (`5` products pre- and post-restart), Python & JS map mutation (`adjustedPrice: 1740.0`, `discountedPrice: 765.0`), CORS preflight (`localhost:5173` & `localhost:3000`), and expanded the Postman collection to 8 automated test folders.

---

## 3. Individual Contribution Summary & Slide/Report Bullets

### Meemansa Sakhla's Individual Responsibilities (Backend — `polyglot-webflux`)
- **Framework & Architecture:** Spring Boot `3.5.6`, Spring WebFlux on Netty, Project Reactor bounded thread pools (`polyglot-worker-*`, `polyglot-benchmark-worker-*`), `ReactorThreadGuard`.
- **Execution & Validation APIs:** `/api/health`, `/api/languages`, `/api/execute`, unified structured `ErrorResponse` + `GlobalExceptionHandler` (`400`, `404`, `429`, `503`).
- **Performance & Observability:** `/api/benchmark`, `/api/benchmark/concurrency?tasks=10`, `/api/metrics/startup` distinguishing readiness latency vs. live JVM/Native uptime.
- **Native AOT Infrastructure:** `NativeRuntimeHintsConfig` (`@RegisterReflectionForBinding` + `PolyglotRuntimeHints`), `jvm-python` (Python+JS), JS-only `native`, and 16 GB+ `native-full` (Python+JS) profiles in `pom.xml`, plus verified Spring AOT metadata generation (`43.6 s`; full `native:compile` executable generation remains blocked on 7.33 GB host RAM).
- **Reactive MongoDB Persistence:** Non-blocking `ScriptRepository` CRUD (`/api/scripts/**`), idempotent 5-product `DataSeeder` & `/api/data/products`, and zero-serialization `/api/data/execute` bridge.
- **Quality & Documentation:** Automated tests across unit, controller (`WebTestClient`), Reactor (`StepVerifier`), security, interop, and MongoDB/CORS specs; Postman test collection; Architecture, Frontend Integration, and MongoDB/Native guides.

---

## 4. Five-Minute Live Project Demonstration Script

1. **0:00 – 0:45 | Architecture & Toolchain Overview:** Show [README.md](../../README.md), explain how Netty event loops stay 100% non-blocking while offloading blocking GraalVM work to `Schedulers.newBoundedElastic`, backed by Reactive MongoDB `polyglotmesh`.
2. **0:45 – 1:30 | Boot & Startup Metrics:** Start `java -jar polyglot-webflux/target/polyglot-webflux-0.0.1-SNAPSHOT.jar`, inspect startup log showing MongoDB seed skipped (5 products present) and hit `GET /api/metrics/startup` (`startupDurationMs`, `processToReadyMs`, live `uptimeMs`).
3. **1:30 – 2:30 | MongoDB Persistence Across Restart (Postman):**
   - `POST /api/scripts` -> create a Python pricing script -> receive `201 Created` + `id`.
   - Restart Spring Boot server cleanly -> call `GET /api/scripts/{id}` -> prove real MongoDB persistence!
   - Show `PUT /api/scripts/{id}` preserves `createdAt`, and `GET /api/scripts/unknown` returns structured `404 RESOURCE_NOT_FOUND`.
4. **2:30 – 3:45 | Zero-Serialization Data Binding & Sandbox Proof:**
   - Call `GET /api/data/products` to list the 5 seeded products.
   - Call `POST /api/data/execute` (`productId: "prod-101"`, Python calculating `adjustedPrice` & `revenue`) -> show Python reading `contextData` and returning `mutatedData.adjustedPrice = 1740.0` directly from the JVM `LinkedHashMap`.
   - Trigger infinite loop (`while True: pass`, `timeoutMs: 1000`) -> aborted cleanly; then hit `/api/health` (`UP`) and try `open('x','w')` -> blocked by sandbox.
5. **3:45 – 4:40 | Benchmarks & 10-Task Concurrency:**
   - Call `POST /api/benchmark` -> show real `polyglotTimeMs`, `mockRestTimeMs`, and `speedupRatio`.
   - Call `POST /api/benchmark/concurrency?tasks=10` -> show 10/10 parallel Python & JS completions (`ENGINE_CONCURRENT_BENCHMARK_SERVICE`, ~`6.3–6.7 req/s`).
6. **4:40 – 5:00 | Automated Tests & Closing:** Summarize `mvn test` suite results and frontend CORS integration readiness (`localhost:5173`, `localhost:3000`).

---

## 5. 30 Technical Viva Questions (Professional English + Easy Hindenglish)

1. **Why did PolyglotMesh choose Spring Boot WebFlux (Netty) instead of Spring MVC (Tomcat)?**  
   *English:* WebFlux uses a small fixed pool of asynchronous Netty event-loop threads to handle thousands of concurrent HTTP and reactive MongoDB connections without dedicating one OS thread per blocked request.  
   *Hindenglish:* MVC mein har request ek thread lock kar leti hai, jabki WebFlux thode event-loop threads se asynchronous non-blocking tarike se zyada concurrent users handle karta hai.

2. **What happens if blocking GraalVM execution runs directly on a Netty event-loop thread, and how did you prevent it?**  
   *English:* Blocking an event loop stalls all concurrent HTTP I/O on that thread. We wrap GraalVM calls in `Mono.fromCallable(...)` subscribed onto dedicated `Schedulers.newBoundedElastic(...)` pools (`polyglot-worker-*`, `polyglot-benchmark-worker-*`) and enforce `ReactorThreadGuard.assertOffloadedFromNonBlockingThread`.  
   *Hindenglish:* Event-loop thread block karne se pura server freeze ho sakta hai, isliye humne `Mono.fromCallable` aur dedicated `polyglot-worker` threads par offload karke `ReactorThreadGuard` lagaya hai.

3. **Why did you create dedicated bounded schedulers instead of relying only on `spring.threads.virtual.enabled=true` and Reactor's global `boundedElastic()`?**  
   *English:* Enabling Spring Boot virtual threads switches global `Schedulers.boundedElastic()` to virtual threads, which triggers Truffle's experimental virtual-thread warning in GraalVM 24.1.0; explicit `Schedulers.newBoundedElastic` keeps execution on bounded platform worker pools with strict thread/queue limits.  
   *Hindenglish:* Virtual threads global scheduler par Truffle warning dete hain, isliye humne explicit bounded platform worker pool (`polyglot-worker-*`) use kiya taaki CPU aur queue controlled rahein.

4. **How does `POST /api/execute` handle syntax/runtime failures vs. invalid API requests?**  
   *English:* Validation or JSON parsing failures return HTTP `400 Bad Request` (`VALIDATION_FAILED` / `MALFORMED_REQUEST`) from `GlobalExceptionHandler`. Guest syntax errors, runtime exceptions, timeouts, and sandbox denials return HTTP `200 OK` with `success: false` and structured `error` because the sandbox safely caught the guest failure.  
   *Hindenglish:* Request galat ho toh `400`, par jab sandbox safely Python/JS code ki galti (syntax/timeout) pakad leta hai toh server HTTP `200` ke saath `success: false` aur `error` bhejta hai.

5. **How does infinite-loop cancellation work without leaking background threads?**  
   *English:* Each request's `timeoutMs` is passed to `PolyglotExecutionService`, whose watchdog closes/interrupts the GraalVM `Context` (`context.close(true)`), forcefully aborting guest loops while Netty remains responsive.  
   *Hindenglish:* `PolyglotExecutionService` ka watchdog timer limit cross hone par GraalVM `Context` ko forcefully interrupt karke band kar deta hai, jisse server hang nahi hota.

6. **How did you distinguish startup duration from live uptime in `GET /api/metrics/startup`?**  
   *English:* `startupDurationMs` (`ApplicationReadyEvent.getTimeTaken()`) and `processToReadyMs` are recorded once at readiness using monotonic clocks, whereas `uptimeMs` dynamically queries `ManagementFactory.getRuntimeMXBean().getUptime()` on every request.  
   *Hindenglish:* Startup time ek baar app ready hone par fix capture hota hai, jabki uptime har API call par live runtime clock se calculate hota hai.

7. **Why do you support both `/api/*` and `/api/v1/*` URL mappings?**  
   *English:* Week 1–2 frontend code calls `/api/v1/execute`, while the Week 3–4 contract specifies `/api/*`. Dual `@RequestMapping` arrays preserve backward compatibility without breaking any client.  
   *Hindenglish:* Purana code `/api/v1/...` call karta hai aur naye plan mein `/api/...` hai; dono rakhne se sab kuch bina toote kaam karta hai.

8. **What is `mockRestTimeMs` in `POST /api/benchmark`?**  
   *English:* `PolyglotBenchmarkService` runs real in-process GraalVM execution for `polyglotTimeMs` and adds a deterministic simulated REST + JSON network penalty (`mockRestTimeMs`) for comparison — it is explicitly labeled as a simulated baseline, not a remote server.  
   *Hindenglish:* `polyglotTimeMs` asli GraalVM execution time hai, aur `mockRestTimeMs` ek simulated REST+JSON comparison baseline hai jisko UI/status mein clear bataya gaya hai.

9. **How does `POST /api/benchmark/concurrency?tasks=10` prevent DoS or resource exhaustion?**  
   *English:* It bounds `tasks` between `1` and `50` (`400 Bad Request` outside range) and uses a fair/bounded `Semaphore(maxConcurrentBenchmarks=2)` that rejects excess concurrent load with `429 Too Many Requests` and always releases in `.doFinally(...)`.  
   *Hindenglish:* Tasks `1..50` ke beech limited hain aur ek `Semaphore` ek time par maximum 2 concurrency suites hi chalne deta hai, usse zyada aane par `429` return hota hai.

10. **Why does `DirectConcurrentBenchmarkGateway` warm up Python & JS once before calling `ConcurrentBenchmarkService.runConcurrencyTest`?**  
    *English:* Aakash's `ConcurrentBenchmarkService` enforces a hardcoded 10-second per-task timeout across parallel Virtual Threads. Lazy first-time Truffle class loading (`11–15s` for cold GraalPy) would fail all parallel tasks on the first call, so a one-time atomic warmup avoids cold failure without altering Aakash's class.  
    *Hindenglish:* Pehli baar Python runtime load hone mein ~11–14 second lagte hain aur Aakash ki service mein 10s fixed timeout hai, isliye ek baar safe warmup karne se 10/10 parallel tasks pass ho jaate hain.

11. **What is Spring Boot AOT (`process-aot`) and why run it before `native:compile`?**  
    *English:* Spring Boot AOT pre-evaluates `@Configuration`, bean wiring, and reactive repositories at build time into generated Java sources and `reflect-config.json` / `resource-config.json`, eliminating runtime classpath scanning in Native Image.  
    *Hindenglish:* AOT build time par hi beans aur config generate kar deta hai taaki native `.exe` ko start hote waqt slow reflection na karni pade.

12. **Why did you use narrow `@RegisterReflectionForBinding` and `RuntimeHintsRegistrar` instead of opening broad JDK reflection?**  
    *English:* Broad reflection bloats image size, increases static-analysis heap usage, and weakens closed-world optimization. We registered only WebFlux DTOs, MongoDB documents, engine models, targeted `PolyglotExecutionService` methods, and minimal Truffle/Polyglot SPI resources.  
    *Hindenglish:* Har class ki reflection kholne se binary bhari ho jaati hai aur memory fail hoti hai; humne sirf zaroori DTOs aur Polyglot bridge hints hi register kiye hain.

13. **What exact blocker prevented completing `polyglot-webflux.exe` compilation locally?**  
    *English:* Oracle GraalVM 21 (`-J-Xmx4g`, capped to `3.56 GB` Serial GC heap on a `7.33 GB` RAM laptop) exhausted heap during `[2/8] Performing analysis...` (`8,731.95 CPU-s`) because Truffle Enterprise + Compiler + GraalJS + WebFlux + Netty + Reactive MongoDB exceed 8 GB headroom — whereas Spring AOT (`prepare-package`) passed cleanly in `43.6 s`.  
    *Hindenglish:* Laptop ki total RAM sirf `7.33 GB` hai (`-Xmx4g` se 3.56 GB milti hai), jo WebFlux + MongoDB + Truffle GraalJS analysis ke liye kam pad gayi; 16 GB+ system par wahi command `.exe` bana degi.

14. **Why does `polyglot-webflux/pom.xml` separate `jvm-python` (active by default) from the `native` profile?**  
    *English:* `polyglot-engine` pulls GraalPy via an `activeByDefault` profile that Maven doesn't automatically disable on downstream builds. Isolating `jvm-python` vs. `native` in `polyglot-webflux/pom.xml` preserves full Python + JS on all JVM builds/tests while keeping `-Pnative` aligned with Aakash's 8 GB GraalJS target.  
    *Hindenglish:* Isse regular JVM runs aur tests mein Python + JS dono milte hain, aur `-Pnative` profile heavy GraalPy ko hata kar 8 GB friendly GraalJS native build set karta hai.

15. **Why does Reactive MongoDB use `ReactiveMongoRepository` instead of standard `MongoRepository` or JPA?**  
    *English:* `ReactiveMongoRepository` uses non-blocking Netty I/O (`mongodb-driver-reactivestreams`) returning `Mono`/`Flux` Publishers, matching WebFlux's event loop, whereas `MongoRepository`/JPA block threads via JDBC or synchronous sockets.  
    *Hindenglish:* `ReactiveMongoRepository` bina thread block kiye asynchronous `Mono`/`Flux` return karta hai, jo WebFlux ke architecture ke saath 100% compatible hai.

16. **How does `ScriptService.updateScript` preserve `createdAt` while updating `updatedAt`?**  
    *English:* It retrieves the existing `ScriptDocument` via `findById`, raises `ResourceNotFoundException` (`404`) if missing, keeps `existing.getCreatedAt()`, mutates `name`, normalized `language`, `code`, and sets `updatedAt` truncated to `ChronoUnit.MILLIS`.  
    *Hindenglish:* Update se pehle purana document DB se laakar uska `createdAt` waise hi rakha jata hai aur sirf `updatedAt` aur content update hota hai.

17. **Why did you truncate `Instant` timestamps to `ChronoUnit.MILLIS` in `ScriptService`?**  
    *English:* Java 21 `Instant.now()` has nanosecond precision, whereas MongoDB BSON `Date` stores millisecond precision. Truncating avoids subtle equality mismatches in tests comparing in-memory objects against MongoDB reloads.  
    *Hindenglish:* MongoDB sirf milliseconds save karta hai aur Java nanoseconds deta hai; `ChronoUnit.MILLIS` karne se DB se wapas aane par timestamp exact match hota hai.

18. **How does `DataSeeder` guarantee idempotent 5-product seeding without blocking live HTTP traffic?**  
    *English:* Implementing `ApplicationRunner`, `DataSeeder` reactively checks `count()`; if `> 0`, it skips insertion cleanly so repeated restarts never duplicate `prod-101`..`prod-105`.  
    *Hindenglish:* Startup par pehle DB count check hota hai — agar data pehle se hai toh dubara insert nahi hota, isliye duplicates kabhi nahi bante.

19. **What startup bug did you fix in `DataSeeder.run()` during live testing?**  
    *English:* MongoDB driver's default `serverSelectionTimeoutMS` is 30 seconds, so calling `.block(Duration.ofSeconds(10))` threw an outer `IllegalStateException` before `.onErrorResume(...)` ran. Adding `.timeout(Duration.ofSeconds(3))` upstream of `.onErrorResume(...)` ensures fast graceful startup even when MongoDB is unreachable.  
    *Hindenglish:* Pehle `.block(10s)` driver ke 30s timeout se pehle error throw kar raha tha; `.timeout(3s)` ko `.onErrorResume` se pehle rakhne se offline DB par bhi app crash nahi hota.

20. **How does zero-serialization data binding work in `POST /api/data/execute`?**  
    *English:* `ProductDataBindingService` converts the MongoDB `ProductDocument` into a Java `LinkedHashMap` (`id`, `product`, `basePrice`, `demandFactor`, `sales`) and passes that live JVM reference directly into GraalVM `executeWithData` as `contextData`. Guest Python/JS reads and writes keys straight in memory without JSON serialization.  
    *Hindenglish:* Hum Java `Map` object ko bina JSON string banaye seedha GraalVM context ko share karte hain, jisse Python aur JS same Java memory ko read aur modify kar paate hain.

21. **How is `HostAccess` safe here without enabling unrestricted filesystem or network access?**  
    *English:* GraalVM Polyglot keeps `allowIO(false)`, `allowCreateProcess(false)`, `allowNativeAccess(false)`, and `allowCreateThread(false)` disabled, restricting filesystem and socket syscalls even when the explicitly bound `Map` is accessible via `HostAccess.ALL`.  
    *Hindenglish:* Humne sirf bound data Map ka access diya hai; file write (`open`), `socket` network call, aur OS command sab sandbox policies se blocked hain.

22. **Why did cold Python `/api/execute` take ~11–14s on initial run while JS took ~1.5s and warm Python ~1.1s?**  
    *English:* Cold GraalPy initializes Python standard library frozen modules and Truffle runtime structures on first context creation, slightly exceeding the `10000 ms` default execution timeout on 8 GB hosts; once cached in JVM, warm Python runs cleanly inside default limits, and JS loads cleanly cold in ~1.5s.  
    *Hindenglish:* GraalPy pehli baar Python libraries memory mein load karta hai jisme ~11–14s lagte hain, uske baad warm run 1 second ke aas-paas ho jaata hai; isliye cold demo mein `timeoutMs: 25000` dena safe rehta hai.

23. **How does `GlobalExceptionHandler` handle `ResourceNotFoundException` vs. `RejectedExecutionException`?**  
    *English:* Missing MongoDB scripts or products throw `ResourceNotFoundException` mapped to HTTP `404 Not Found` (`RESOURCE_NOT_FOUND`), while exhausted bounded pools or semaphores throw `RejectedExecutionException` mapped to HTTP `429 Too Many Requests` (`EXECUTION_CAPACITY_EXCEEDED`).  
    *Hindenglish:* Missing ID par `404` aur server overloaded hone par `429` structured JSON error format mein return hota hai.

24. **Why do you configure both `CorsWebFilter` and `WebFluxConfigurer.addCorsMappings`?**  
    *English:* `CorsWebFilter` intercepts browser `OPTIONS` preflight requests early in the reactive `WebFilter` chain (`localhost:5173`, `localhost:3000`, `127.0.0.1:*`), ensuring preflight headers succeed even on validation or error paths.  
    *Hindenglish:* `CorsWebFilter` browser ki `OPTIONS` preflight check ko controller se pehle hi pass kar deta hai taaki React frontend CORS error na de.

25. **How did you test your reactive code without needing a live Netty socket in unit tests?**  
    *English:* We used Project Reactor `StepVerifier` (`reactor-test`) to assert `Mono`/`Flux` emissions and errors, Mockito mocks for service isolation, and `WebTestClient` (`@WebFluxTest` + `@SpringBootTest`) for end-to-end reactive HTTP & JSON assertions.  
    *Hindenglish:* Unit streams ke liye `StepVerifier` aur controller HTTP tests ke liye `WebTestClient` use kiya hai, aur last mein live JAR par actual MongoDB restart test bhi chalaya.

26. **How did you prove MongoDB persistence works beyond mocks?**  
    *English:* We launched packaged Server #1 (`18081`), created a script via `POST /api/scripts`, forcefully terminated PID #1, started Server #2 (`18082`), and loaded the exact persisted script ID (`HTTP 200`), confirmed `products` stayed at `5` (no duplicates), updated preserving `createdAt`, deleted (`204`), and verified `404`.  
    *Hindenglish:* Humne `POST` se script save karke pura JVM server band kiya, naya server port `18082` par chalaya, aur usi ID se wahi script dubara MongoDB se wapas load karke proof diya.

27. **Why do `GET /api/scripts` and `GET /api/data/products` return `Flux<T>` directly instead of `Mono<List<T>>`?**  
    *English:* Returning `Flux<T>` enables Spring WebFlux reactive JSON array streaming with backpressure support rather than buffering an entire collection in memory before serialization begins.  
    *Hindenglish:* `Flux` items ko streaming fashion mein JSON array ke roop mein bhejta hai bina saara data pehle memory mein buffer kiye.

28. **How is `polyglot-webflux` configured to override the MongoDB database in staging/production?**  
    *English:* `application.yml` uses Spring placeholder syntax `${MONGODB_URI:mongodb://localhost:27017/polyglotmesh}`, defaulting cleanly for local development while accepting `MONGODB_URI` env var overrides with zero hardcoded secrets.  
    *Hindenglish:* `application.yml` mein `${MONGODB_URI:...}` laga hai jisse production mein sirf environment variable badal kar dusre MongoDB se connect kiya ja sakta hai.

29. **What changes are still required on `polyglotmesh-frontend` to connect Week 3 & Week 4 features?**  
    *English:* Currently `src/App.jsx` stores scripts in `localStorage`, sends hardcoded `MOCK_MONGO_PRODUCTS`, and computes `simulatedRestMs = polyMs + 16` locally. Frontend teammates only need to swap `fetch` targets to `/api/scripts`, `/api/data/products`, `/api/data/execute`, `/api/benchmark`, and `/api/metrics/startup` per `FRONTEND_INTEGRATION_GUIDE.md`.  
    *Hindenglish:* Frontend abhi local storage aur dummy products use kar raha hai; Sachin/Sai ko bas `fetch` URLs hamare `/api/scripts`, `/api/data/*`, aur `/api/benchmark` APIs se connect karne hain.

30. **How did your Git workflow protect both individual ownership and teammate code during team integration?**  
    *English:* Before merging `origin/develop`, I created a local backup branch (`backup/feature-backend-webflux-2026-12-14`), ran a clean merge preserving Aakash's `polyglot-engine` files untouched, ignored generated build/binary files in `.gitignore`, and kept all APIs, persistence, and tests scoped cleanly inside `polyglot-webflux/`.  
    *Hindenglish:* Merge se pehle backup branch banayi, Aakash ke `polyglot-engine` aur frontend code ko bina overwrite kiye integrate kiya, aur apna saara backend kaam `polyglot-webflux/` mein clean tests aur docs ke saath rakha.
