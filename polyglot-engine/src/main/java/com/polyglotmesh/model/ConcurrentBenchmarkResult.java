
package com.polyglotmesh.model;

public class ConcurrentBenchmarkResult {

    private int totalRequests;
    private int successfulRequests;
    private int failedRequests;

    private long totalWallClockTimeMs;

    private double averageLatencyMs;
    private double requestsPerSecond;

    public ConcurrentBenchmarkResult() {
    }

    public ConcurrentBenchmarkResult(
            int totalRequests,
            int successfulRequests,
            int failedRequests,
            long totalWallClockTimeMs,
            double averageLatencyMs) {

        this.totalRequests = Math.max(0, totalRequests);

        this.successfulRequests =
                Math.max(0, successfulRequests);

        this.failedRequests =
                Math.max(0, failedRequests);

        this.totalWallClockTimeMs =
                Math.max(1, totalWallClockTimeMs);

        this.averageLatencyMs =
                Math.round(Math.max(0, averageLatencyMs) * 10.0)
                        / 10.0;

        // Overall throughput includes successful and failed requests.
        this.requestsPerSecond =
                Math.round(
                        ((double) this.totalRequests
                                / (this.totalWallClockTimeMs / 1000.0))
                                * 10.0
                ) / 10.0;
    }

    public int getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(int totalRequests) {
        this.totalRequests = Math.max(0, totalRequests);
        calculateThroughput();
    }

    public int getSuccessfulRequests() {
        return successfulRequests;
    }

    public void setSuccessfulRequests(int successfulRequests) {
        this.successfulRequests = Math.max(0, successfulRequests);
    }

    public int getFailedRequests() {
        return failedRequests;
    }

    public void setFailedRequests(int failedRequests) {
        this.failedRequests = Math.max(0, failedRequests);
    }

    public long getTotalWallClockTimeMs() {
        return totalWallClockTimeMs;
    }

    public void setTotalWallClockTimeMs(long totalWallClockTimeMs) {
        this.totalWallClockTimeMs =
                Math.max(1, totalWallClockTimeMs);

        calculateThroughput();
    }

    public double getAverageLatencyMs() {
        return averageLatencyMs;
    }

    public void setAverageLatencyMs(double averageLatencyMs) {
        this.averageLatencyMs =
                Math.round(Math.max(0, averageLatencyMs) * 10.0)
                        / 10.0;
    }

    public double getRequestsPerSecond() {
        return requestsPerSecond;
    }

    public void setRequestsPerSecond(double requestsPerSecond) {
        this.requestsPerSecond = Math.max(0, requestsPerSecond);
    }

    private void calculateThroughput() {

        requestsPerSecond = Math.round(
                ((double) totalRequests
                        / (totalWallClockTimeMs / 1000.0)) * 10.0
        ) / 10.0;
    }

    @Override
    public String toString() {
        return "ConcurrentBenchmarkResult{" +
                "totalRequests=" + totalRequests +
                ", successfulRequests=" + successfulRequests +
                ", failedRequests=" + failedRequests +
                ", totalWallClockTimeMs=" + totalWallClockTimeMs +
                ", averageLatencyMs=" + averageLatencyMs +
                ", requestsPerSecond=" + requestsPerSecond +
                '}';
    }
}