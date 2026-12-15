# PolyglotMesh — Frontend Integration Contract (`polyglotmesh-frontend` -> `polyglot-webflux`)

> **Target Team:** React UI (Sachin) & Monaco Editor Integration (Sai)  
> **Backend Module:** `polyglot-webflux` (`http://127.0.0.1:8080` / `http://localhost:8080`)  
> **CORS Support:** `http://localhost:5173`, `http://localhost:3000`, `http://127.0.0.1:5173`, `http://127.0.0.1:3000` (`GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`, `HEAD`)

---

## 1. Current Frontend Gaps Observed (`polyglotmesh-frontend/src/App.jsx`)

Inspection of `polyglotmesh-frontend/src/App.jsx` shows that live code execution already integrates with `POST http://localhost:8080/api/v1/execute`, while four Week 3–4 frontend panels currently rely on client-side state/mocks:

| Feature Area | Current Frontend Behavior (`src/App.jsx`) | Backend Endpoint Ready on `polyglot-webflux` | Required Frontend Owner Change |
| :--- | :--- | :--- | :--- |
| **Saved Scripts** | Persisted only in browser `localStorage` (`STORAGE_KEY`) via `handleSaveScript` / `handleDeleteScript` | `POST /api/scripts`, `GET /api/scripts`, `GET /api/scripts/{id}`, `PUT /api/scripts/{id}`, `DELETE /api/scripts/{id}` | Replace `localStorage` reads/writes with async `fetch` calls to `/api/scripts` |
| **Product Dataset** | Hardcoded array `MOCK_MONGO_PRODUCTS` (`Cloud GPU Cluster`, `Enterprise AI License`, etc.) | `GET /api/data/products` (backed by MongoDB `polyglotmesh.products`) | Fetch seeded products on mount (`useEffect`) and render a product selector |
| **Zero-Serialization Data Binding** | Passes `MOCK_MONGO_PRODUCTS` inline to `POST /api/v1/execute` via `contextData` | `POST /api/data/execute` (accepts `{ productId, language, code }`) | Send selected `productId` + Monaco code to `/api/data/execute`; render `execution` + `mutatedData` |
| **Benchmark Metrics** | Locally approximates REST latency (`const simulatedRestMs = polyMs + 16`) | `POST /api/benchmark` & `POST /api/benchmark/concurrency?tasks=10` | Call live benchmark endpoint(s) and display real `polyglotTimeMs`, `mockRestTimeMs`, `speedupRatio`, and `requestsPerSecond` |
| **Runtime & Startup Info** | Not currently displayed in header/metrics drawer | `GET /api/metrics/startup` | Poll or fetch once on startup to show JVM/Native mode, startup latency, and live uptime |

> Both canonical `/api/...` and versioned `/api/v1/...` paths are mapped identically on every backend controller for backward compatibility.

---

## 2. Script CRUD APIs (Replace `localStorage` in `App.jsx`)

### Request Payload (`POST /api/scripts` & `PUT /api/scripts/{id}`)
```json
{
  "name": "Dynamic Pricing Formula",
  "language": "python",
  "code": "print(contextData['basePrice'] * contextData['demandFactor'])"
}
```
Validation rules:
- `name`: non-blank, max 120 chars
- `language`: normalized by `LanguageService` (`python`, `py`, `javascript`, `js`)
- `code`: non-blank, max 20,000 chars

### Response Payload (`201 Created` / `200 OK`)
```json
{
  "id": "675d1f...",
  "name": "Dynamic Pricing Formula",
  "language": "python",
  "code": "print(contextData['basePrice'] * contextData['demandFactor'])",
  "createdAt": "2026-12-14T15:30:00.123Z",
  "updatedAt": "2026-12-14T15:30:00.123Z"
}
```

### Endpoint Reference
- **Create:** `POST http://localhost:8080/api/scripts` -> `201 Created` (`ScriptDocument`)
- **List (Sorted newest-first by `updatedAt`):** `GET http://localhost:8080/api/scripts` -> `200 OK` (`ScriptDocument[]`)
- **Load Single:** `GET http://localhost:8080/api/scripts/{id}` -> `200 OK` or `404 Not Found` (`errorCode: "RESOURCE_NOT_FOUND"`)
- **Update (Preserves `createdAt`):** `PUT http://localhost:8080/api/scripts/{id}` -> `200 OK` or `404 Not Found`
- **Delete:** `DELETE http://localhost:8080/api/scripts/{id}` -> `204 No Content` or `404 Not Found`

### Suggested React Replacement Snippet (`App.jsx`)
```javascript
const API_BASE = 'http://localhost:8080/api';

// Load saved scripts from MongoDB on mount
useEffect(() => {
  fetch(`${API_BASE}/scripts`)
    .then((res) => res.json())
    .then((scripts) => Array.isArray(scripts) && setSavedScripts(scripts))
    .catch((err) => console.error('Failed to load scripts:', err));
}, []);

// Replace handleSaveScript
const handleSaveScript = async () => {
  const cleanName = scriptName.trim();
  if (!cleanName) return;

  const res = await fetch(`${API_BASE}/scripts`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      name: cleanName,
      language: activeTab,
      code: codeState[activeTab]
    })
  });
  if (res.ok) {
    const saved = await res.json();
    setSavedScripts((prev) => [saved, ...prev]);
    setScriptName('');
  }
};
```

---

## 3. Product Preview & Zero-Serialization Data Binding APIs

### Load Seeded Products (`GET /api/data/products`)
Returns `200 OK` JSON array sorted by `id`:
```json
[
  { "id": "prod-101", "product": "Cloud Compute Plan", "price": 1200.0, "demand": 1.45, "sales": 320 },
  { "id": "prod-102", "product": "Enterprise License", "price": 850.0, "demand": 1.30, "sales": 540 },
  { "id": "prod-103", "product": "Analytics Add-on", "price": 400.0, "demand": 1.15, "sales": 410 },
  { "id": "prod-104", "product": "Managed Vector Store", "price": 600.0, "demand": 1.60, "sales": 275 },
  { "id": "prod-105", "product": "Edge API Gateway", "price": 300.0, "demand": 1.10, "sales": 780 }
]
```

### Execute Script Against Selected Product (`POST /api/data/execute`)
Important contract note: `ProductDataBindingService` converts the MongoDB `ProductDocument` directly into a shared Java `Map<String, Object>` named `contextData` inside GraalVM with keys:
- `id` (`String`)
- `product` (`String`)
- `basePrice` (`double`)
- `demandFactor` (`double`)
- `sales` (`int`)

**Note for default template `tpl-3` in `App.jsx`:** Existing template `tpl-3` expects `contextData.get("products")` (a list). When integrating `/api/data/execute`, pass a selected `productId` (e.g. `"prod-101"`) and update scripts operating on a single product to read `contextData['basePrice']`, `contextData['demandFactor']`, and `contextData['sales']`, mutating keys directly onto `contextData`:

#### Request
```json
{
  "productId": "prod-101",
  "language": "python",
  "code": "adjusted = round(contextData['basePrice'] * contextData['demandFactor'], 2)\ncontextData['adjustedPrice'] = adjusted\nprint(contextData['product'], adjusted)",
  "timeoutMs": 10000
}
```

#### Response (`200 OK`, or `404 Not Found` if `productId` does not exist)
```json
{
  "execution": {
    "success": true,
    "language": "python",
    "output": "Cloud Compute Plan 1740.0\n",
    "error": null,
    "executionTimeMs": 14
  },
  "mutatedData": {
    "id": "prod-101",
    "product": "Cloud Compute Plan",
    "basePrice": 1200.0,
    "demandFactor": 1.45,
    "sales": 320,
    "adjustedPrice": 1740.0
  }
}
```

---

## 4. Benchmark, Concurrency & Startup Metrics APIs

### A. Single Benchmark (`POST /api/benchmark`)
Replaces client-side `polyMs + 16` estimation with engine-measured execution vs simulated REST baseline (`PolyglotBenchmarkService`):
```json
// Request
{ "language": "python", "code": "print(10 + 20)" }
```
Response fields (`BenchmarkResponseDto`):
- `language`, `success`, `polyglotTimeMs`, `mockRestTimeMs`, `speedupRatio`, `latencySavedMs`, `output`, `error`

### B. Concurrency Benchmark (`POST /api/benchmark/concurrency?tasks=10`)
Invokes `ConcurrentBenchmarkService.runConcurrencyTest(tasks)` (bounded `1..50`, default `10`, guarded by a max-2 concurrent benchmark semaphore; returns `400` out of range or `429` if saturated):
Response fields (`ConcurrentBenchmarkResponseDto`):
- `totalRequests`, `successfulRequests`, `failedRequests`, `totalWallClockTimeMs`, `averageLatencyMs`, `requestsPerSecond`, `executionSource`

### C. Startup & Runtime Metrics (`GET /api/metrics/startup`)
Response fields (`StartupMetricsResponse`):
- `runtimeMode` (`"JVM"` or `"NATIVE_IMAGE"`), `ready`, `startupDurationMs`, `processToReadyMs`, `uptimeMs`, `uptimeSupported`, `engineStartupIntegration`, `firstExecutionTimeMs`, `engineTotalStartupTimeMs`

---

## 5. Standard Error Contract (`ErrorResponse`)

All validation (`400`), missing document (`404`), malformed JSON (`400`), or capacity saturation (`429`) responses share this uniform schema:
```json
{
  "success": false,
  "status": 404,
  "errorCode": "RESOURCE_NOT_FOUND",
  "error": "Not Found",
  "message": "Product not found with id: unknown-999",
  "path": "/api/data/execute",
  "timestamp": "2026-12-14T15:30:00Z",
  "details": []
}
```
Frontend components should read `result?.details?.join(', ') || result?.message` for clean user alerts.
