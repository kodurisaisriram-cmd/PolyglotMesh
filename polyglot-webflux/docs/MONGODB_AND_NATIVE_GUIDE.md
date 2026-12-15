# PolyglotMesh — Reactive MongoDB & GraalVM Native Image Guide (`polyglot-webflux`)

---

## 1. Reactive MongoDB Setup (`polyglotmesh`)

### Dependencies & Configuration
- **Starter:** `spring-boot-starter-data-mongodb-reactive` (non-blocking Reactive Streams MongoDB driver; zero blocking `MongoRepository`, JPA, or Hibernate).
- **Connection URI ([application.yml](../src/main/resources/application.yml)):**
```yaml
spring:
  data:
    mongodb:
      uri: ${MONGODB_URI:mongodb://localhost:27017/polyglotmesh}
```

### Verifying Local MongoDB Service (Windows)
Check that MongoDB Server (`8.3.x`) is running before starting persistence demos:
```cmd
sc query MongoDB
mongosh --quiet --eval "db.adminCommand({ ping: 1 })"
```
To override the target database URI (e.g. Atlas or non-default port):
```cmd
set MONGODB_URI=mongodb://127.0.0.1:27017/polyglotmesh
mvn -f polyglot-webflux/pom.xml spring-boot:run
```

### Collections & Models
1. **`scripts` Collection (`ScriptDocument` + `ScriptRepository`)**
   - Document fields: `id`, `name`, `language`, `code`, `createdAt` (`Instant`), `updatedAt` (`Instant`)
   - Sorted listing query: `findAllByOrderByUpdatedAtDesc()`
   - Update behavior (`ScriptService`): preserves original `createdAt`, refreshes `updatedAt` (truncated to millisecond BSON precision), throws `ResourceNotFoundException` (`404`) for unknown IDs.
2. **`products` Collection (`ProductDocument` + `ProductRepository` + `DataSeeder`)**
   - Document fields: `id`, `product`, `price`, `demand`, `sales`
   - Idempotent startup seeding (`DataSeeder` implementing `ApplicationRunner`): checks `productRepository.count()` and inserts 5 illustrative demonstration records (`prod-101` through `prod-105`) only when empty.
   - Graceful degradation: catches database connectivity errors during non-DB unit/test contexts with `.onErrorResume(...)` without substituting fake data during live `/api/scripts` or `/api/data/*` requests.

Inspect collections directly with `mongosh`:
```cmd
mongosh polyglotmesh --eval "db.scripts.find().pretty(); db.products.find().pretty();"
```

---

## 2. Spring Boot AOT & GraalVM Native Image Compilation

### Required Toolchain (Windows x64)
1. **Oracle GraalVM JDK 21** (`21.0.12+7.1` verified) with `JAVA_HOME` set and `%JAVA_HOME%\bin` on `PATH`
2. **Visual Studio 2022 Build Tools** (`Desktop development with C++`, Windows 11/10 SDK, `cl.exe` x64 native tools)
3. **Apache Maven `3.9.15`**

Run from **x64 Native Tools Command Prompt for VS 2022** (or initialize via `vcvars64.bat`):
```cmd
call "C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools\VC\Auxiliary\Build\vcvars64.bat"
set JAVA_HOME=C:\Program Files\graalvm-jdk-21.0.12+7.1
set PATH=%JAVA_HOME%\bin;%PATH%
java -version
native-image --version
mvn -version
where cl
```

### Build Profiles Architecture (`pom.xml`)
Because Spring Boot AOT (`prepare-package`) passed locally while full GraalVM Native Image compilation (`native:compile`) remained blocked on a `7.33 GB` physical RAM laptop (`-J-Xmx4g` / `3.56 GB` Serial GC heap exhaustion in `[2/8] Performing analysis...`), `polyglot-webflux/pom.xml` clearly separates JVM development from both Native profiles:

| Profile | Activation | Included Guest Languages | Target Hardware & Status |
| :--- | :--- | :--- | :--- |
| `jvm-python` | Default (`<activeByDefault>true</activeByDefault>`) | **Python (`GraalPy 24.1.0`) + JavaScript (`GraalJS 24.1.0`)** | **Primary Verified Runtime** — full JVM, JUnit/WebTestClient tests, runnable fat JAR, MongoDB persistence & Python/JS data binding |
| `native` | Explicit (`-Pnative`) | **JavaScript (`GraalJS 24.1.0`) only** (`org.graalvm.polyglot:python` excluded) | Lightweight JS-only native profile (`-Ob --parallelism=2 -J-Xmx4g`); Spring AOT passed (`43.6 s`), `.exe` build blocked by `7.33 GB` RAM locally (`16 GB+` recommended) |
| `native-full` | Explicit (`-Pnative-full`) | **Python (`GraalPy 24.1.0`) + JavaScript (`GraalJS 24.1.0`)** | Full dual-language native build (`-Ob --parallelism=4 -J-Xmx8g`) preserved for **16 GB+ RAM** systems |

### Build Commands (JVM Verified Locally; Native Intended for 16 GB+ Hosts)
```cmd
REM 1. Build runnable full-polyglot JVM fat JAR (Python + JavaScript — VERIFIED)
mvn -f polyglot-webflux/pom.xml clean package

REM 2. Verify Spring Boot AOT metadata generation (JVM-side — VERIFIED)
mvn -f polyglot-webflux/pom.xml clean -Pnative prepare-package -DskipTests

REM 3. Compile JavaScript-only Native Image (requires 16 GB+ RAM; blocked on 7.33 GB host)
cd polyglot-webflux
mvn -Pnative clean prepare-package native:compile -DskipTests

REM 4. Compile full Python + JavaScript Native Image (requires 16 GB+ RAM)
cd polyglot-webflux
mvn -Pnative-full clean prepare-package native:compile -DskipTests
```

### Registered AOT Reflection & Resource Hints (`NativeRuntimeHintsConfig`)
- `@RegisterReflectionForBinding`: `ExecutionRequestDto`, `ExecutionResponseDto`, `BenchmarkRequestDto`, `BenchmarkResponseDto`, `ConcurrentBenchmarkResponseDto`, `StartupMetricsResponse`, `HealthResponse`, `LanguageInfoDto`, `SupportedLanguagesResponse`, `ErrorResponse`, `ProductDocument`, `ScriptDocument`, `ScriptRequestDto`, `DataExecutionRequest`, `DataExecutionResponse`, `DataExecutionResponse.ExecutionSummary`, `ExecutionRequest`, `ExecutionResponse`.
- `PolyglotRuntimeHints` (`RuntimeHintsRegistrar`): registers narrow `INVOKE_PUBLIC_CONSTRUCTORS` / `INVOKE_PUBLIC_METHODS` hints on `PolyglotExecutionService`, `PolyglotBenchmarkService`, `ConcurrentBenchmarkService`, `StartupMetricsService`, `ProductDataBindingService`, targeted `ACCESS` field hints (`IOHelper`, `Management`), and Polyglot/Truffle SPI service patterns (`META-INF/services/org.graalvm.polyglot.*`, `META-INF/services/com.oracle.truffle.*`, `META-INF/graalvm/*`).
