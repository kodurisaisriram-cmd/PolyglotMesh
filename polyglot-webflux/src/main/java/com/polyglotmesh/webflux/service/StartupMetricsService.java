package com.polyglotmesh.webflux.service;

import com.polyglotmesh.model.StartupMetrics;
import com.polyglotmesh.webflux.WebfluxApplication;
import com.polyglotmesh.webflux.dto.StartupMetricsResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Service recording application startup readiness timing and live runtime metrics.
 *
 * <p>Captures one-time startup measurements when {@link ApplicationReadyEvent} fires
 * while querying live process uptime dynamically via {@link RuntimeMetricsProvider}.
 */
@Service
public class StartupMetricsService implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger log = LoggerFactory.getLogger(StartupMetricsService.class);
    private static final String ENGINE_STARTUP_CLASS = "com.polyglotmesh.service.StartupMetricsService";

    private final RuntimeMetricsProvider runtimeMetricsProvider;
    private final com.polyglotmesh.service.StartupMetricsService engineStartupMetricsService;
    private final long serviceInitNanos;
    private final boolean engineStartupAvailable;
    private final AtomicBoolean readyRecorded = new AtomicBoolean(false);

    private volatile Long startupDurationMs;
    private volatile Long processToReadyMs;
    private volatile Instant readyTimestamp;

    public StartupMetricsService(RuntimeMetricsProvider runtimeMetricsProvider) {
        this(runtimeMetricsProvider, null);
    }

    @Autowired
    public StartupMetricsService(
            RuntimeMetricsProvider runtimeMetricsProvider,
            @Nullable com.polyglotmesh.service.StartupMetricsService engineStartupMetricsService) {
        this.runtimeMetricsProvider = runtimeMetricsProvider;
        this.engineStartupMetricsService = engineStartupMetricsService;
        this.serviceInitNanos = System.nanoTime();
        this.engineStartupAvailable = engineStartupMetricsService != null || isClassPresent(ENGINE_STARTUP_CLASS);
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!readyRecorded.compareAndSet(false, true)) {
            return;
        }

        long nowNanos = System.nanoTime();
        Duration timeTaken = event != null ? event.getTimeTaken() : null;
        long measuredStartupMs = (timeTaken != null)
                ? Math.max(0L, timeTaken.toMillis())
                : TimeUnit.NANOSECONDS.toMillis(Math.max(0L, nowNanos - serviceInitNanos));

        Long runtimeUptimeAtReady = runtimeMetricsProvider.getUptimeMs();
        long measuredProcessToReadyMs = (runtimeUptimeAtReady != null)
                ? runtimeUptimeAtReady
                : TimeUnit.NANOSECONDS.toMillis(Math.max(0L, nowNanos - WebfluxApplication.getProcessLaunchNanos()));

        this.startupDurationMs = measuredStartupMs;
        this.processToReadyMs = measuredProcessToReadyMs;
        this.readyTimestamp = Instant.now();

        log.info("Application ready [mode={}, startupDurationMs={}, processToReadyMs={}, runtimeId={}]",
                runtimeMetricsProvider.getRuntimeMode(),
                this.startupDurationMs,
                this.processToReadyMs,
                runtimeMetricsProvider.getRuntimeId());
    }

    /**
     * Returns an immutable snapshot of startup timing and live runtime uptime.
     */
    public StartupMetricsResponse getStartupMetrics() {
        Long liveUptimeMs = runtimeMetricsProvider.getUptimeMs();

        StartupMetricsResponse response = new StartupMetricsResponse();
        response.setApplication("PolyglotMesh");
        response.setModule("polyglot-webflux");
        response.setRuntimeMode(runtimeMetricsProvider.getRuntimeMode());
        response.setRuntimeId(runtimeMetricsProvider.getRuntimeId());
        response.setJvmName(System.getProperty("java.vm.name", "unknown"));
        response.setJvmVendor(System.getProperty("java.vm.vendor", "unknown"));
        response.setJavaVersion(System.getProperty("java.version", "unknown"));
        response.setReady(readyRecorded.get());
        response.setStartupDurationMs(startupDurationMs);
        response.setProcessToReadyMs(processToReadyMs);
        response.setUptimeMs(liveUptimeMs);
        response.setUptimeSupported(liveUptimeMs != null);
        response.setProcessStartTime(WebfluxApplication.getProcessLaunchInstant());
        response.setReadyTimestamp(readyTimestamp);
        response.setTimestamp(Instant.now());
        response.setEngineStartupIntegration(engineStartupAvailable ? "INTEGRATED" : "PENDING_MERGE");
        if (engineStartupMetricsService != null) {
            StartupMetrics engineMetrics = engineStartupMetricsService.getStartupMetrics();
            if (engineStartupMetricsService.isFirstExecutionRecorded()) {
                response.setFirstExecutionTimeMs(engineMetrics.getFirstExecutionTimeMs());
                response.setEngineTotalStartupTimeMs(engineMetrics.getTotalStartupTimeMs());
            }
        }
        return response;
    }

    private boolean isClassPresent(String className) {
        try {
            Class.forName(className, false, getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ex) {
            return false;
        }
    }
}
