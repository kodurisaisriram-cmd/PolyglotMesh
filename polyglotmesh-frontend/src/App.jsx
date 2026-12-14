import React, { useEffect, useState } from 'react';
import Editor from '@monaco-editor/react';
import './App.css';

const STORAGE_KEY = 'polyglotmesh_saved_scripts_v1';

const MOCK_MONGO_PRODUCTS = {
  products: [
    { id: 'prod-101', product: 'Cloud GPU Cluster', category: 'Compute', price: 1200.0, demand: 1.45, sales: 320 },
    { id: 'prod-102', product: 'Enterprise AI License', category: 'Software', price: 850.0, demand: 1.30, sales: 540 },
    { id: 'prod-103', product: 'Edge Runtime Node', category: 'Compute', price: 400.0, demand: 0.95, sales: 190 },
    { id: 'prod-104', product: 'Managed Vector DB', category: 'Database', price: 600.0, demand: 1.60, sales: 410 },
    { id: 'prod-105', product: 'API Gateway Pro', category: 'Networking', price: 300.0, demand: 1.10, sales: 780 }
  ]
};

const STARTER_CODE = {
  python: `# Python Dynamic Pricing Engine
data = {"basePrice": 100, "demandFactor": 1.5}
final_price = data["basePrice"] * data["demandFactor"]

print("--- PolyglotMesh Pricing Algorithm ---")
print(f"Base Price    : \${data['basePrice']}")
print(f"Demand Factor : {data['demandFactor']}")
print(f"Final Price   : \${final_price}")
`,
  javascript: `// JavaScript Tier Validation Logic
const price = 150;
const tier = price > 100 ? "Premium Tier" : "Standard Tier";

console.log("--- PolyglotMesh Tier Validator ---");
console.log("Calculated Price : $" + price);
console.log("Assigned Tier    : " + tier);
`
};

const DEFAULT_SAVED_SCRIPTS = [
  {
    id: 'tpl-1',
    name: 'Dynamic Pricing Formula',
    language: 'python',
    code: STARTER_CODE.python
  },
  {
    id: 'tpl-2',
    name: 'Enterprise Tier Check',
    language: 'javascript',
    code: STARTER_CODE.javascript
  },
  {
    id: 'tpl-3',
    name: 'MongoDB Data Binding Demo',
    language: 'python',
    code: `# Enable "Bind Mock MongoDB Data" above before clicking Run!
products = contextData.get("products")
total_revenue = 0.0

print("DYNAMIC PRODUCT PRICING (IN-MEMORY)")
print("---------------------------------------")
for i in range(products.size()):
    p = products.get(i)
    name = str(p.get("product"))
    price = float(p.get("price"))
    demand = float(p.get("demand"))
    sales = int(p.get("sales"))
    new_price = price * (1 + (demand - 1) * 0.10)
    total_revenue += new_price * sales
    print(f"{name:22} \${price:7.2f} -> \${new_price:7.2f}")

contextData["totalProjectedRevenue"] = round(total_revenue, 2)
print("---------------------------------------")
print(f"Total Projected Revenue: \${total_revenue:,.2f}")
`
  }
];

export default function App() {
  const [activeTab, setActiveTab] = useState('python');
  const [codeState, setCodeState] = useState(STARTER_CODE);
  const [bindMockData, setBindMockData] = useState(false);
  const [scriptName, setScriptName] = useState('');
  const [savedScripts, setSavedScripts] = useState(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : DEFAULT_SAVED_SCRIPTS;
    } catch {
      return DEFAULT_SAVED_SCRIPTS;
    }
  });

  const [consoleOutput, setConsoleOutput] = useState({
    status: 'idle',
    message: 'Click "▶ Run" to execute code natively inside GraalVM.',
    timeMs: null,
    contextData: null
  });

  const [metrics, setMetrics] = useState({
    polyglotMs: null,
    mockRestMs: null,
    savedMs: null,
    speedup: null
  });

  const [loading, setLoading] = useState(false);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(savedScripts));
    } catch {
      // Ignore storage quota errors
    }
  }, [savedScripts]);

  const handleEditorChange = (value) => {
    setCodeState((prev) => ({
      ...prev,
      [activeTab]: value || ''
    }));
  };

  const handleSaveScript = () => {
    const cleanName = scriptName.trim();
    if (!cleanName) return;

    const newScript = {
      id: `script-${Date.now()}`,
      name: cleanName,
      language: activeTab,
      code: codeState[activeTab]
    };

    setSavedScripts((prev) => [newScript, ...prev]);
    setScriptName('');
  };

  const handleLoadScript = (script) => {
    setActiveTab(script.language);
    setCodeState((prev) => ({
      ...prev,
      [script.language]: script.code
    }));
    if (script.code.includes('contextData')) {
      setBindMockData(true);
    }
  };

  const handleDeleteScript = (e, id) => {
    e.stopPropagation();
    setSavedScripts((prev) => prev.filter((s) => s.id !== id));
  };

  const handleRun = async () => {
    setLoading(true);
    setConsoleOutput({
      status: 'running',
      message: 'Submitting code to GraalVM sandbox...',
      timeMs: null,
      contextData: null
    });

    const currentCode = codeState[activeTab];
    const languagePayload = activeTab === 'javascript' ? 'js' : 'python';

    const requestBody = {
      language: languagePayload,
      code: currentCode,
      timeoutMs: 25000
    };

    if (bindMockData) {
      requestBody.contextData = structuredClone(MOCK_MONGO_PRODUCTS);
    }

    try {
      const response = await fetch('http://localhost:8080/api/v1/execute', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(requestBody)
      });

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        const errMsg = result?.details?.length
          ? `${result.message}: ${result.details.join(', ')}`
          : (result?.message || `Server returned HTTP ${response.status}`);
        setConsoleOutput({
          status: 'error',
          message: errMsg,
          timeMs: 0,
          contextData: null
        });
        return;
      }

      const polyMs = Math.max(1, result.executionTimeMs || 1);
      // Simulated traditional REST microservice baseline (+16ms network & JSON overhead)
      const simulatedRestMs = polyMs + 16;
      const speedup = (simulatedRestMs / polyMs).toFixed(1);

      setMetrics({
        polyglotMs: polyMs,
        mockRestMs: simulatedRestMs,
        savedMs: simulatedRestMs - polyMs,
        speedup
      });

      if (result.success) {
        setConsoleOutput({
          status: 'success',
          message: result.output || '(Execution finished with no output)',
          timeMs: result.executionTimeMs,
          contextData: result.contextData || null
        });
      } else {
        setConsoleOutput({
          status: 'error',
          message: result.error || 'Execution failed',
          timeMs: result.executionTimeMs,
          contextData: null
        });
      }
    } catch (err) {
      setConsoleOutput({
        status: 'error',
        message: `[Connection Error] Could not connect to WebFlux backend at http://localhost:8080/api/v1/execute\n\nDetails: ${err.message}`,
        timeMs: 0,
        contextData: null
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="ide-container">
      {/* Header */}
      <header className="ide-header">
        <div className="ide-title">
          <span>🚀 PolyglotMesh</span>
          <span className="badge">GraalVM In-Memory Runtime</span>
        </div>
        <div className="header-subtitle">
          Zero Network Overhead Sandbox &amp; Data Binding IDE
        </div>
      </header>

      {/* Toolbar / Language Tabs */}
      <div className="toolbar">
        <div className="tabs">
          <button
            className={`tab-btn ${activeTab === 'python' ? 'active' : ''}`}
            onClick={() => setActiveTab('python')}
          >
            🐍 Python
          </button>
          <button
            className={`tab-btn ${activeTab === 'javascript' ? 'active' : ''}`}
            onClick={() => setActiveTab('javascript')}
          >
            ⚡ JavaScript
          </button>
        </div>

        <div className="toolbar-actions">
          <label className="data-toggle" title="Pass mock MongoDB product records directly into contextData">
            <input
              type="checkbox"
              checked={bindMockData}
              onChange={(e) => setBindMockData(e.target.checked)}
            />
            <span>🗄️ Bind Mock MongoDB Data</span>
          </label>

          <button className="run-btn" onClick={handleRun} disabled={loading}>
            {loading ? '⏳ Running...' : '▶ Run'}
          </button>
        </div>
      </div>

      {/* Main Workspace: Saved Scripts Sidebar | Monaco Editor | Metrics + Console */}
      <div className="workspace">
        {/* Week 4: Saved Scripts Sidebar */}
        <aside className="sidebar">
          <div className="sidebar-header">Saved Polyglot Scripts</div>

          <div className="save-box">
            <input
              className="save-input"
              type="text"
              placeholder="Script name..."
              value={scriptName}
              onChange={(e) => setScriptName(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && handleSaveScript()}
            />
            <button className="save-btn" onClick={handleSaveScript}>
              Save
            </button>
          </div>

          <div className="script-list">
            {savedScripts.map((script) => (
              <div
                key={script.id}
                className="script-item"
                onClick={() => handleLoadScript(script)}
                title="Click to load into editor"
              >
                <div className="script-meta">
                  <span className="script-name">{script.name}</span>
                  <span className="script-lang">{script.language}</span>
                </div>
                <button
                  className="delete-btn"
                  onClick={(e) => handleDeleteScript(e, script.id)}
                  title="Delete script"
                >
                  ✕
                </button>
              </div>
            ))}
          </div>
        </aside>

        {/* Monaco Code Editor */}
        <div className="editor-pane">
          <Editor
            height="100%"
            language={activeTab}
            value={codeState[activeTab]}
            onChange={handleEditorChange}
            theme="vs-dark"
            options={{
              fontSize: 14,
              minimap: { enabled: false },
              scrollBeyondLastLine: false,
              automaticLayout: true,
              tabSize: 4
            }}
          />
        </div>

        {/* Week 3 Metrics + Console Output */}
        <div className="console-pane">
          <div className="metrics-grid">
            <div className="metric-card highlight">
              <div className="metric-label">Polyglot Engine</div>
              <div className="metric-value fast">
                {metrics.polyglotMs !== null ? `${metrics.polyglotMs} ms` : '--'}
              </div>
              <div className="metric-sub">In-Memory JVM</div>
            </div>

            <div className="metric-card">
              <div className="metric-label">Mock REST Call</div>
              <div className="metric-value slow">
                {metrics.mockRestMs !== null ? `${metrics.mockRestMs} ms` : '--'}
              </div>
              <div className="metric-sub">Simulated Network</div>
            </div>

            <div className="metric-card">
              <div className="metric-label">Speedup</div>
              <div className="metric-value">
                {metrics.speedup !== null ? `${metrics.speedup}x` : '--'}
              </div>
              <div className="metric-sub">
                {metrics.savedMs !== null ? `Saved ${metrics.savedMs} ms` : 'Run to measure'}
              </div>
            </div>
          </div>

          <div className="console-header">
            <span>Terminal Output</span>
            {consoleOutput.timeMs !== null && (
              <span className="metric-pill">⏱ {consoleOutput.timeMs} ms</span>
            )}
          </div>

          <div className="console-body">
            {consoleOutput.status === 'idle' && (
              <span className="console-info">{consoleOutput.message}</span>
            )}
            {consoleOutput.status === 'running' && (
              <span className="console-info">{consoleOutput.message}</span>
            )}
            {consoleOutput.status === 'success' && (
              <span className="console-success">{consoleOutput.message}</span>
            )}
            {consoleOutput.status === 'error' && (
              <span className="console-error">{consoleOutput.message}</span>
            )}

            {consoleOutput.contextData && (
              <div className="context-box">
                <div className="context-title">
                  Mutated In-Memory contextData (Zero-Serialization Return):
                </div>
                {JSON.stringify(
                  {
                    totalProjectedRevenue: consoleOutput.contextData.totalProjectedRevenue,
                    productCount: consoleOutput.contextData.products?.length
                  },
                  null,
                  2
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
