package com.polyglotmesh;

import com.polyglotmesh.model.BenchmarkResponse;
import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.model.PolyglotScript;
import com.polyglotmesh.model.StartupMetrics;
import com.polyglotmesh.service.MockMongoService;
import com.polyglotmesh.service.PolyglotBenchmarkService;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.service.ProductDataBindingService;
import com.polyglotmesh.service.ScriptStorageService;
import com.polyglotmesh.service.StartupMetricsService;

public class Main {
    public static void main(String[] args) {
        long appStart = System.currentTimeMillis();

        // Initialize Core Services
        PolyglotExecutionService executionService = new PolyglotExecutionService();
        long initTimeMs = System.currentTimeMillis() - appStart;

        StartupMetricsService startupMetricsService =
                new StartupMetricsService(appStart, initTimeMs, "JVM-GRAALVM-21");
        PolyglotBenchmarkService benchmarkService = new PolyglotBenchmarkService();
        MockMongoService mongoService = new MockMongoService();
        ProductDataBindingService dataBindingService =
                new ProductDataBindingService(mongoService, executionService);
        ScriptStorageService scriptStorageService = new ScriptStorageService(executionService);

        // [MODULE 1 & 3] JavaScript Execution + Performance Benchmark
         System.out.println("[1/4] Testing GraalJS & Polyglot vs. Mock REST Benchmark...");
        BenchmarkResponse jsBench = benchmarkService.benchmark(
                "js",
                "const tier = 150 > 100 ? 'Premium' : 'Standard'; console.log('JS Tier:', tier);"
        );
        if (jsBench.isSuccess()) {
            startupMetricsService.recordFirstExecution(jsBench.getPolyglotTimeMs());
        }
        System.out.println("  Output        : " + jsBench.getOutput());
        System.out.println("  Polyglot Time : " + jsBench.getPolyglotTimeMs() + " ms");
        System.out.println("  Mock REST Time: " + jsBench.getMockRestTimeMs() + " ms (Saved "
                + jsBench.getLatencySavedMs() + " ms)\n");

        // [MODULE 2] Security Sandbox Audit (File System Lockdown)
        System.out.println("[2/4] Testing Security Sandbox (Blocking Host File Read)...");
        ExecutionResponse sandboxAudit = executionService.execute(
                "python",
                "with open('C:\\\\Windows\\\\System32\\\\drivers\\\\etc\\\\hosts', 'r') as f: print(f.read())",
                45000
        );
        System.out.println("  Allowed?      : " + sandboxAudit.isSuccess() + " (Expected: false)");
        System.out.println("  Sandbox Status: " + sandboxAudit.getError() + "\n");

        // [MODULE 4A] Mock MongoDB -> Java -> Python Native Pricing
        System.out.println("[3/4] Running Mock MongoDB -> Java -> Python Data Binding...");
        ExecutionResponse dataResult = dataBindingService.runDynamicPricingAnalysis();
        System.out.println("  Success       : " + dataResult.isSuccess());
        System.out.println("  Time          : " + dataResult.getExecutionTimeMs() + " ms");
        System.out.println(dataResult.getOutput() + "\n");

        // [MODULE 4B] Saved Script CRUD + GraalVM Execution
        System.out.println("[4/4] Saving, Loading & Executing Custom IDE Script...");
        PolyglotScript saved = scriptStorageService.saveScript(
                "Final Review Check",
                "python",
                "print('PolyglotMesh All 4 Weeks Verified!')"
        );
        ExecutionResponse scriptRun = scriptStorageService.runSavedScript(saved.getId());
        System.out.println("  Saved Script  : " + saved.getId() + " (" + saved.getName() + ")");
        System.out.println("  Success       : " + scriptRun.isSuccess());
        System.out.println("  Output        : " + scriptRun.getOutput() + "\n");

        // Startup Metrics Summary
        StartupMetrics metrics = startupMetricsService.getStartupMetrics();
        System.out.println("----------------------------------------------------------");
        System.out.println("Startup Metrics : " + metrics);
        System.out.println("==========================================================");
        
        System.exit(0);
    }
}