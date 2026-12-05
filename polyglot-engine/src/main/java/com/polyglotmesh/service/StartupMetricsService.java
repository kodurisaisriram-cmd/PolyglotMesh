
package com.polyglotmesh.service;

import com.polyglotmesh.model.StartupMetrics;

public class StartupMetricsService {

    private final long applicationStartTime;
    private final long serviceInitializationTime;
    private final String executionMode;

    private long firstExecutionTime;
    private boolean firstExecutionRecorded;

    public StartupMetricsService(
            long applicationStartTime,
            long serviceInitializationTime,
            String executionMode) {

        this.applicationStartTime = applicationStartTime;
        this.serviceInitializationTime =
                Math.max(0, serviceInitializationTime);

        this.executionMode = executionMode == null
                ? "UNKNOWN"
                : executionMode;
    }

    /**
     * Records only the first successful execution duration.
     */
    public synchronized void recordFirstExecution(long executionTime) {

        if (!firstExecutionRecorded) {
            firstExecutionTime = Math.max(0, executionTime);
            firstExecutionRecorded = true;
        }
    }

    /**
     * Returns the current startup metrics.
     *
     * Total startup time is calculated as:
     * Service Initialization + First Execution.
     */
    public synchronized StartupMetrics getStartupMetrics() {

        long totalStartupTime = firstExecutionRecorded
                ? serviceInitializationTime + firstExecutionTime
                : 0;

        return new StartupMetrics(
                serviceInitializationTime,
                firstExecutionRecorded ? firstExecutionTime : 0,
                totalStartupTime,
                executionMode
        );
    }

    public long getApplicationStartTime() {
        return applicationStartTime;
    }

    public long getServiceInitializationTime() {
        return serviceInitializationTime;
    }

    public String getExecutionMode() {
        return executionMode;
    }

    public synchronized boolean isFirstExecutionRecorded() {
        return firstExecutionRecorded;
    }

    public synchronized long getFirstExecutionTime() {
        return firstExecutionRecorded ? firstExecutionTime : 0;
    }
}