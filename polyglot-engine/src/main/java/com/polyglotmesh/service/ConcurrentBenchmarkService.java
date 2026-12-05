
package com.polyglotmesh.service;

import com.polyglotmesh.model.ConcurrentBenchmarkResult;
import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class ConcurrentBenchmarkService {

    private final PolyglotExecutionService executionService;

    public ConcurrentBenchmarkService(
            PolyglotExecutionService executionService) {
        this.executionService = executionService;
    }

    /**
     * Executes mixed Python and JavaScript requests concurrently
     * using Java 21 virtual threads.
     */
    public ConcurrentBenchmarkResult runConcurrencyTest(int numTasks) {

        if (numTasks <= 0) {
            throw new IllegalArgumentException(
                    "Number of tasks must be greater than zero."
            );
        }

        ExecutorService executor =
                Executors.newVirtualThreadPerTaskExecutor();

        List<Future<ExecutionResponse>> futures = new ArrayList<>();

        int successCount = 0;
        int failureCount = 0;
        int completedCount = 0;

        long cumulativeLatencyMs = 0;

        long startTime = System.nanoTime();

        try {

            // Submit all tasks concurrently
            for (int i = 1; i <= numTasks; i++) {

                final int id = i;

                Callable<ExecutionResponse> task;

                if (id % 2 == 0) {

                    // Python task
                    String code =
                            "x = " + id + " * 15\n"
                                    + "print(f'Python Task #" + id
                                    + " Result: {x}')";

                    task = () -> executionService.execute(
                            new ExecutionRequest("python", code, 10000)
                    );

                } else {

                    // JavaScript task
                    String code =
                            "const res = " + id + " * 20; "
                                    + "console.log('JS Task #" + id
                                    + " Result: ' + res);";

                    task = () -> executionService.execute(
                            new ExecutionRequest("js", code, 10000)
                    );
                }

                futures.add(executor.submit(task));
            }

            // Collect results
            for (Future<ExecutionResponse> future : futures) {

                try {

                    ExecutionResponse response = future.get();

                    completedCount++;

                    if (response == null) {
                        failureCount++;
                        continue;
                    }

                    cumulativeLatencyMs +=
                            Math.max(0, response.getExecutionTimeMs());

                    if (response.isSuccess()) {
                        successCount++;
                    } else {
                        failureCount++;
                    }

                } catch (ExecutionException | CancellationException e) {

                    completedCount++;
                    failureCount++;

                    System.err.println(
                            "Task failed: " + e.getMessage()
                    );
                }
            }

        } catch (InterruptedException e) {

            // Cancel unfinished tasks if interrupted
            for (Future<ExecutionResponse> future : futures) {
                future.cancel(true);
            }

            failureCount += numTasks - completedCount;

            Thread.currentThread().interrupt();

            System.err.println(
                    "Concurrency test interrupted: " + e.getMessage()
            );

        } finally {

            executor.shutdownNow();
        }

        long totalWallClockTimeMs =
                (System.nanoTime() - startTime) / 1_000_000;

        totalWallClockTimeMs =
                Math.max(1, totalWallClockTimeMs);

        // Average latency of responses that completed
        double avgLatency = completedCount > 0
                ? (double) cumulativeLatencyMs / completedCount
                : 0.0;

        return new ConcurrentBenchmarkResult(
                numTasks,
                successCount,
                failureCount,
                totalWallClockTimeMs,
                avgLatency
        );
    }
}