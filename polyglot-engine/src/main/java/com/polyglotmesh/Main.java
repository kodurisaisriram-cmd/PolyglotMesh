
package com.polyglotmesh;

import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.model.StartupMetrics;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.service.StartupMetricsService;

public class Main {

    public static void main(String[] args) {

        long applicationStartTime = System.nanoTime();

        System.out.println("========================================");
        System.out.println("     POLYGLOT MESH - STARTUP REPORT");
        System.out.println("========================================");

        String executionMode = detectExecutionMode();

        System.out.println("Execution Mode : " + executionMode);
        System.out.println("----------------------------------------");

        long serviceStartTime = System.nanoTime();

        PolyglotExecutionService executionService =
                new PolyglotExecutionService();

        long serviceInitializationTime =
                (System.nanoTime() - serviceStartTime) / 1_000_000;

        StartupMetricsService metricsService =
                new StartupMetricsService(
                        applicationStartTime,
                        serviceInitializationTime,
                        executionMode
                );

        System.out.println(
                "Service Initialization: "
                        + serviceInitializationTime + " ms"
        );

        // JavaScript execution
        System.out.println("\n========== JAVASCRIPT TEST ==========");

        String jsCode =
                "let message = 'Hello from GraalVM JavaScript!';"
                        + "message;";

        ExecutionResponse jsResponse =
                executionService.execute(
                        "javascript",
                        jsCode,
                        15000
                );

        printResult(jsResponse);

        if (jsResponse != null) {
            metricsService.recordFirstExecution(
                    jsResponse.getExecutionTimeMs()
            );
        }

        // Python execution
        System.out.println("\n========== PYTHON TEST ==========");

        String pythonCode =
                "message = 'Hello from GraalVM Python!'\n"
                        + "print(message)";

        ExecutionResponse pythonResponse =
                executionService.execute(
                        "python",
                        pythonCode,
                        30000
                );

        printResult(pythonResponse);

        // Startup metrics
        System.out.println("\n========== STARTUP METRICS ==========");

        StartupMetrics metrics =
                metricsService.getStartupMetrics();

        System.out.println(
                "Execution Mode          : "
                        + metrics.getExecutionMode()
        );

        System.out.println(
                "Service Initialization  : "
                        + metrics.getServiceInitializationTimeMs()
                        + " ms"
        );

        System.out.println(
                "First Execution         : "
                        + metrics.getFirstExecutionTimeMs()
                        + " ms"
        );

        System.out.println(
                "Total Startup Time      : "
                        + metrics.getTotalStartupTimeMs()
                        + " ms"
        );

        System.out.println("========================================");
        System.out.println("       EXECUTION COMPLETED");
        System.out.println("========================================");
    }

    private static void printResult(ExecutionResponse response) {

        if (response == null) {
            System.out.println("No response received.");
            return;
        }

        System.out.println("Language : " + response.getLanguage());
        System.out.println("Success  : " + response.isSuccess());

        if (response.isSuccess()) {
            System.out.println("Output   : " + response.getOutput());
        } else {
            System.out.println("Error    : " + response.getError());
        }

        System.out.println(
                "Time     : " + response.getExecutionTimeMs() + " ms"
        );
    }

    private static String detectExecutionMode() {

        String nativeImageProperty =
                System.getProperty("org.graalvm.nativeimage.imagecode");

        return nativeImageProperty != null
                ? "Native Image"
                : "JVM";
    }
}
