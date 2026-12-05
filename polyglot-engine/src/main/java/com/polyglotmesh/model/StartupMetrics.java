
package com.polyglotmesh.model;

public class StartupMetrics {

    private long serviceInitializationTimeMs;
    private long firstExecutionTimeMs;
    private long totalStartupTimeMs;
    private String executionMode;

    public StartupMetrics() {
    }

    public StartupMetrics(
            long serviceInitializationTimeMs,
            long firstExecutionTimeMs,
            long totalStartupTimeMs,
            String executionMode) {

        this.serviceInitializationTimeMs =
                Math.max(0, serviceInitializationTimeMs);

        this.firstExecutionTimeMs =
                Math.max(0, firstExecutionTimeMs);

        this.totalStartupTimeMs =
                Math.max(0, totalStartupTimeMs);

        this.executionMode = executionMode;
    }

    public long getServiceInitializationTimeMs() {
        return serviceInitializationTimeMs;
    }

    public void setServiceInitializationTimeMs(
            long serviceInitializationTimeMs) {
        this.serviceInitializationTimeMs =
                Math.max(0, serviceInitializationTimeMs);
    }

    public long getFirstExecutionTimeMs() {
        return firstExecutionTimeMs;
    }

    public void setFirstExecutionTimeMs(long firstExecutionTimeMs) {
        this.firstExecutionTimeMs =
                Math.max(0, firstExecutionTimeMs);
    }

    public long getTotalStartupTimeMs() {
        return totalStartupTimeMs;
    }

    public void setTotalStartupTimeMs(long totalStartupTimeMs) {
        this.totalStartupTimeMs =
                Math.max(0, totalStartupTimeMs);
    }

    public String getExecutionMode() {
        return executionMode;
    }

    public void setExecutionMode(String executionMode) {
        this.executionMode = executionMode;
    }

    @Override
    public String toString() {
        return "StartupMetrics{" +
                "serviceInitializationTimeMs=" +
                serviceInitializationTimeMs +
                ", firstExecutionTimeMs=" +
                firstExecutionTimeMs +
                ", totalStartupTimeMs=" +
                totalStartupTimeMs +
                ", executionMode='" + executionMode + '\'' +
                '}';
    }
}
