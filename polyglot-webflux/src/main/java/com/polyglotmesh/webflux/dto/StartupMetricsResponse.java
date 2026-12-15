package com.polyglotmesh.webflux.dto;

import java.time.Instant;

/**
 * Data Transfer Object exposing application startup timing, runtime identification,
 * and live JVM/native uptime metrics for GET /api/v1/metrics/startup and GET /api/metrics/startup.
 *
 * <p>Explicitly separates one-time startup duration ({@code startupDurationMs} and
 * {@code processToReadyMs}) from live runtime uptime ({@code uptimeMs}).
 */
public class StartupMetricsResponse {

    private String application;
    private String module;
    private String runtimeMode;
    private String runtimeId;
    private String jvmName;
    private String jvmVendor;
    private String javaVersion;
    private boolean ready;
    private Long startupDurationMs;
    private Long processToReadyMs;
    private Long uptimeMs;
    private boolean uptimeSupported;
    private Instant processStartTime;
    private Instant readyTimestamp;
    private Instant timestamp;
    private String engineStartupIntegration;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Long firstExecutionTimeMs;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private Long engineTotalStartupTimeMs;

    public StartupMetricsResponse() {
    }

    public String getApplication() {
        return application;
    }

    public void setApplication(String application) {
        this.application = application;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getRuntimeMode() {
        return runtimeMode;
    }

    public void setRuntimeMode(String runtimeMode) {
        this.runtimeMode = runtimeMode;
    }

    public String getRuntimeId() {
        return runtimeId;
    }

    public void setRuntimeId(String runtimeId) {
        this.runtimeId = runtimeId;
    }

    public String getJvmName() {
        return jvmName;
    }

    public void setJvmName(String jvmName) {
        this.jvmName = jvmName;
    }

    public String getJvmVendor() {
        return jvmVendor;
    }

    public void setJvmVendor(String jvmVendor) {
        this.jvmVendor = jvmVendor;
    }

    public String getJavaVersion() {
        return javaVersion;
    }

    public void setJavaVersion(String javaVersion) {
        this.javaVersion = javaVersion;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public Long getStartupDurationMs() {
        return startupDurationMs;
    }

    public void setStartupDurationMs(Long startupDurationMs) {
        this.startupDurationMs = startupDurationMs;
    }

    public Long getProcessToReadyMs() {
        return processToReadyMs;
    }

    public void setProcessToReadyMs(Long processToReadyMs) {
        this.processToReadyMs = processToReadyMs;
    }

    public Long getUptimeMs() {
        return uptimeMs;
    }

    public void setUptimeMs(Long uptimeMs) {
        this.uptimeMs = uptimeMs;
    }

    public boolean isUptimeSupported() {
        return uptimeSupported;
    }

    public void setUptimeSupported(boolean uptimeSupported) {
        this.uptimeSupported = uptimeSupported;
    }

    public Instant getProcessStartTime() {
        return processStartTime;
    }

    public void setProcessStartTime(Instant processStartTime) {
        this.processStartTime = processStartTime;
    }

    public Instant getReadyTimestamp() {
        return readyTimestamp;
    }

    public void setReadyTimestamp(Instant readyTimestamp) {
        this.readyTimestamp = readyTimestamp;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getEngineStartupIntegration() {
        return engineStartupIntegration;
    }

    public void setEngineStartupIntegration(String engineStartupIntegration) {
        this.engineStartupIntegration = engineStartupIntegration;
    }

    public Long getFirstExecutionTimeMs() {
        return firstExecutionTimeMs;
    }

    public void setFirstExecutionTimeMs(Long firstExecutionTimeMs) {
        this.firstExecutionTimeMs = firstExecutionTimeMs;
    }

    public Long getEngineTotalStartupTimeMs() {
        return engineTotalStartupTimeMs;
    }

    public void setEngineTotalStartupTimeMs(Long engineTotalStartupTimeMs) {
        this.engineTotalStartupTimeMs = engineTotalStartupTimeMs;
    }
}
