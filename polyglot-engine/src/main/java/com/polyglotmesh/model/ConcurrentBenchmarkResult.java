package com.polyglotmesh.model;

public class ConcurrentBenchmarkResult {
    private int totalRequests;
    private int successfulRequests;
    private int failedRequests;
    private long totalWallClockTimeMs;
    private double averageLatencyMs;
    private double requestsPerSecond;

    public ConcurrentBenchmarkResult() {}

    public ConcurrentBenchmarkResult(int totalRequests, int successfulRequests, int failedRequests, 
                                   long totalWallClockTimeMs, double averageLatencyMs) {
        this.totalRequests = totalRequests;
        this.successfulRequests = successfulRequests;
        this.failedRequests = failedRequests;
        this.totalWallClockTimeMs = Math.max(totalWallClockTimeMs, 1);
        this.averageLatencyMs = Math.round(averageLatencyMs * 10.0) / 10.0;
        this.requestsPerSecond = Math.round(((double) totalRequests / (this.totalWallClockTimeMs / 1000.0)) * 10.0) / 10.0;
    }

    public int getTotalRequests() { return totalRequests; }
    public int getSuccessfulRequests() { return successfulRequests; }
    public int getFailedRequests() { return failedRequests; }
    public long getTotalWallClockTimeMs() { return totalWallClockTimeMs; }
    public double getAverageLatencyMs() { return averageLatencyMs; }
    public double getRequestsPerSecond() { return requestsPerSecond; }
}