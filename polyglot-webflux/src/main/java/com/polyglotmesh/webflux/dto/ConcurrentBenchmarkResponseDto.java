package com.polyglotmesh.webflux.dto;

/**
 * Data Transfer Object representing concurrent multi-language benchmark results
 * returned by POST /api/v1/benchmark/concurrency and POST /api/benchmark/concurrency.
 *
 * <p>Mirrors {@code com.polyglotmesh.model.ConcurrentBenchmarkResult} fields
 * while explicitly reporting the execution source.
 */
public class ConcurrentBenchmarkResponseDto {

    private int totalRequests;
    private int successfulRequests;
    private int failedRequests;
    private long totalWallClockTimeMs;
    private double averageLatencyMs;
    private double requestsPerSecond;
    private String executionSource;

    public ConcurrentBenchmarkResponseDto() {
    }

    public ConcurrentBenchmarkResponseDto(int totalRequests,
                                          int successfulRequests,
                                          int failedRequests,
                                          long totalWallClockTimeMs,
                                          double averageLatencyMs,
                                          double requestsPerSecond,
                                          String executionSource) {
        this.totalRequests = totalRequests;
        this.successfulRequests = successfulRequests;
        this.failedRequests = failedRequests;
        this.totalWallClockTimeMs = totalWallClockTimeMs;
        this.averageLatencyMs = averageLatencyMs;
        this.requestsPerSecond = requestsPerSecond;
        this.executionSource = executionSource;
    }

    public int getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(int totalRequests) {
        this.totalRequests = totalRequests;
    }

    public int getSuccessfulRequests() {
        return successfulRequests;
    }

    public void setSuccessfulRequests(int successfulRequests) {
        this.successfulRequests = successfulRequests;
    }

    public int getFailedRequests() {
        return failedRequests;
    }

    public void setFailedRequests(int failedRequests) {
        this.failedRequests = failedRequests;
    }

    public long getTotalWallClockTimeMs() {
        return totalWallClockTimeMs;
    }

    public void setTotalWallClockTimeMs(long totalWallClockTimeMs) {
        this.totalWallClockTimeMs = totalWallClockTimeMs;
    }

    public double getAverageLatencyMs() {
        return averageLatencyMs;
    }

    public void setAverageLatencyMs(double averageLatencyMs) {
        this.averageLatencyMs = averageLatencyMs;
    }

    public double getRequestsPerSecond() {
        return requestsPerSecond;
    }

    public void setRequestsPerSecond(double requestsPerSecond) {
        this.requestsPerSecond = requestsPerSecond;
    }

    public String getExecutionSource() {
        return executionSource;
    }

    public void setExecutionSource(String executionSource) {
        this.executionSource = executionSource;
    }
}
