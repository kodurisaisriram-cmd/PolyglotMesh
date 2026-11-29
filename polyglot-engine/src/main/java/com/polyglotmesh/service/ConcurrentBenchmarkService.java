package com.polyglotmesh.service;

import com.polyglotmesh.model.ConcurrentBenchmarkResult;
import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ConcurrentBenchmarkService {

    private final PolyglotExecutionService executionService;

    public ConcurrentBenchmarkService(PolyglotExecutionService executionService) {
        this.executionService = executionService;
    }

    /**
     * Executes a batch of mixed Python and JavaScript requests concurrently
     */
    public ConcurrentBenchmarkResult runConcurrencyTest(int numTasks) {
        // Use Java 21 Virtual Threads (or high-concurrency thread pool)
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

        List<Callable<ExecutionResponse>> tasks = new ArrayList<>();

        for (int i = 1; i <= numTasks; i++) {
            final int id = i;
            if (id % 2 == 0) {
                // Python Task
                tasks.add(() -> {
                    String code = "x = " + id + " * 15\nprint(f'Python Task #" + id + " Result: {x}')";
                    return executionService.execute(new ExecutionRequest("python", code, 10000));
                });
            } else {
                // JavaScript Task
                tasks.add(() -> {
                    String code = "const res = " + id + " * 20; console.log('JS Task #" + id + " Result: ' + res);";
                    return executionService.execute(new ExecutionRequest("js", code, 10000));
                });
            }
        }

        long startTime = System.currentTimeMillis();
        int successCount = 0;
        int failureCount = 0;
        long cumulativeLatencyMs = 0;

        try {
            // Run all tasks simultaneously in parallel
            List<Future<ExecutionResponse>> futures = executor.invokeAll(tasks);

            for (Future<ExecutionResponse> future : futures) {
                ExecutionResponse res = future.get();
                cumulativeLatencyMs += res.getExecutionTimeMs();
                if (res.isSuccess()) {
                    successCount++;
                } else {
                    failureCount++;
                }
            }
        } catch (Exception e) {
            System.err.println("Concurrency execution interrupted: " + e.getMessage());
        } finally {
            executor.shutdown();
        }

        long totalWallClockTimeMs = System.currentTimeMillis() - startTime;
        double avgLatency = (double) cumulativeLatencyMs / numTasks;

        return new ConcurrentBenchmarkResult(numTasks, successCount, failureCount, totalWallClockTimeMs, avgLatency);
    }
}