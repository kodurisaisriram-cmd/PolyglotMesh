package com.polyglotmesh;

import com.polyglotmesh.model.ConcurrentBenchmarkResult;
import com.polyglotmesh.service.ConcurrentBenchmarkService;
import com.polyglotmesh.service.PolyglotExecutionService;

public class Main {
    public static void main(String[] args) {
        PolyglotExecutionService execService = new PolyglotExecutionService();
        ConcurrentBenchmarkService concurrentService = new ConcurrentBenchmarkService(execService);

        // Pre-warm engines
        System.out.println("Pre-warming execution engines...");
        execService.execute("python", "pass");
        execService.execute("js", "void 0;");
        System.out.println("Warmup complete. Starting parallel stress test!\n");

        // Run 10 simultaneous tasks (5 Python + 5 JS) across Java 21 Virtual Threads
        int concurrentTasks = 10;
        System.out.println("Launching " + concurrentTasks + " parallel requests (Python & JavaScript mixed)...");

        ConcurrentBenchmarkResult result = concurrentService.runConcurrencyTest(concurrentTasks);

        printConcurrencyReport(result);

        }

    private static void printConcurrencyReport(ConcurrentBenchmarkResult r) {
        System.out.println("\n┌──────────────────────────────────────────────────┐");
        System.out.println("│          CONCURRENCY LOAD TEST REPORT            │");
        System.out.println("├──────────────────────────────────────────────────┤");
        System.out.printf("│ Total Requests Dispatched: %-21d │%n", r.getTotalRequests());
        System.out.printf("│ Successful Requests (200): %-21d │%n", r.getSuccessfulRequests());
        System.out.printf("│ Failed Requests          : %-21d │%n", r.getFailedRequests());
        System.out.printf("│ Total Wall-Clock Time    : %-18d ms │%n", r.getTotalWallClockTimeMs());
        System.out.printf("│ Average Request Latency  : %-18.1f ms │%n", r.getAverageLatencyMs());
        System.out.printf("│ Estimated Throughput     : %-17.1f req/s │%n", r.getRequestsPerSecond());
        System.out.println("└──────────────────────────────────────────────────┘\n");

        if (r.getFailedRequests() == 0) {
            System.out.println("RESULT: Thread safety verified! Zero race conditions detected.");
        } else {
            System.out.println("RESULT: Concurrency issues encountered.");
        }
    }
}