package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.WebfluxApplication;
import com.polyglotmesh.webflux.dto.StartupMetricsResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.support.GenericApplicationContext;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartupMetricsServiceTest {

    @Test
    @DisplayName("Pre-ready state reports ready=false and null startup durations without fabricating numbers")
    void testPreReadyMetricsDoNotFabricateStartupDuration() {
        RuntimeMetricsProvider provider = new StubRuntimeMetricsProvider(125L, "1234@host", "JVM");
        StartupMetricsService service = new StartupMetricsService(provider);

        StartupMetricsResponse snapshot = service.getStartupMetrics();

        assertFalse(snapshot.isReady());
        assertNull(snapshot.getStartupDurationMs());
        assertNull(snapshot.getProcessToReadyMs());
        assertNull(snapshot.getReadyTimestamp());
        assertEquals(125L, snapshot.getUptimeMs());
        assertTrue(snapshot.isUptimeSupported());
        assertEquals("JVM", snapshot.getRuntimeMode());
        assertEquals("1234@host", snapshot.getRuntimeId());
        assertEquals("INTEGRATED", snapshot.getEngineStartupIntegration());
    }

    @Test
    @DisplayName("Distinguishes fixed startup duration from advancing runtime uptime after ApplicationReadyEvent")
    void testStartupDurationRemainsFixedWhileUptimeAdvances() {
        AtomicLong simulatedUptime = new AtomicLong(950L);
        RuntimeMetricsProvider provider = new RuntimeMetricsProvider() {
            @Override
            public Long getUptimeMs() {
                return simulatedUptime.get();
            }

            @Override
            public String getRuntimeId() {
                return "9876@dev-box";
            }

            @Override
            public String getRuntimeMode() {
                return "JVM";
            }
        };

        StartupMetricsService service = new StartupMetricsService(provider);
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            SpringApplication app = new SpringApplication(WebfluxApplication.class);
            ApplicationReadyEvent readyEvent = new ApplicationReadyEvent(
                    app,
                    new String[0],
                    context,
                    Duration.ofMillis(640)
            );
            service.onApplicationEvent(readyEvent);

            simulatedUptime.set(2500L);
            StartupMetricsResponse laterSnapshot = service.getStartupMetrics();

            assertTrue(laterSnapshot.isReady());
            assertEquals(640L, laterSnapshot.getStartupDurationMs());
            assertEquals(950L, laterSnapshot.getProcessToReadyMs());
            assertEquals(2500L, laterSnapshot.getUptimeMs());
            assertNotNull(laterSnapshot.getReadyTimestamp());

            // Subsequent ApplicationReadyEvent must not overwrite initial startup metrics
            ApplicationReadyEvent secondEvent = new ApplicationReadyEvent(
                    app,
                    new String[0],
                    context,
                    Duration.ofMillis(9999)
            );
            service.onApplicationEvent(secondEvent);
            assertEquals(640L, service.getStartupMetrics().getStartupDurationMs());
        }
    }

    @Test
    @DisplayName("Handles unsupported RuntimeMXBean uptime gracefully using monotonic fallback")
    void testUnsupportedUptimeFallback() {
        RuntimeMetricsProvider provider = new StubRuntimeMetricsProvider(null, "unavailable", "NATIVE_IMAGE");
        StartupMetricsService service = new StartupMetricsService(provider);

        try (GenericApplicationContext context = new GenericApplicationContext()) {
            ApplicationReadyEvent readyEvent = new ApplicationReadyEvent(
                    new SpringApplication(WebfluxApplication.class),
                    new String[0],
                    context,
                    Duration.ofMillis(85)
            );
            service.onApplicationEvent(readyEvent);
        }

        StartupMetricsResponse snapshot = service.getStartupMetrics();

        assertTrue(snapshot.isReady());
        assertFalse(snapshot.isUptimeSupported());
        assertNull(snapshot.getUptimeMs());
        assertEquals(85L, snapshot.getStartupDurationMs());
        assertNotNull(snapshot.getProcessToReadyMs());
        assertTrue(snapshot.getProcessToReadyMs() >= 0L);
        assertEquals("NATIVE_IMAGE", snapshot.getRuntimeMode());
        assertEquals("unavailable", snapshot.getRuntimeId());
    }

    @Test
    @DisplayName("Default JvmRuntimeMetricsProvider reads real ManagementFactory RuntimeMXBean")
    void testDefaultJvmRuntimeMetricsProvider() {
        RuntimeMetricsProvider.JvmRuntimeMetricsProvider provider =
                new RuntimeMetricsProvider.JvmRuntimeMetricsProvider();

        Long uptime = provider.getUptimeMs();
        assertNotNull(uptime);
        assertTrue(uptime >= 0L);
        assertNotNull(provider.getRuntimeId());
        assertFalse(provider.getRuntimeId().isBlank());
        assertEquals("JVM", provider.getRuntimeMode());
    }

    @Test
    @DisplayName("Exposes recorded first-execution engine metrics when integrated with StartupMetricsService bean")
    void testEngineStartupMetricsPropagation() {
        RuntimeMetricsProvider provider = new StubRuntimeMetricsProvider(200L, "4321@host", "JVM");
        com.polyglotmesh.service.StartupMetricsService engineMetrics =
                new com.polyglotmesh.service.StartupMetricsService(System.currentTimeMillis(), 120L, "JVM-GRAALVM-21");
        StartupMetricsService service = new StartupMetricsService(provider, engineMetrics);

        assertNull(service.getStartupMetrics().getFirstExecutionTimeMs());
        engineMetrics.recordFirstExecution(45L);

        StartupMetricsResponse snapshot = service.getStartupMetrics();
        assertEquals(45L, snapshot.getFirstExecutionTimeMs());
        assertEquals(165L, snapshot.getEngineTotalStartupTimeMs());
        assertEquals("INTEGRATED", snapshot.getEngineStartupIntegration());
    }

    private record StubRuntimeMetricsProvider(Long uptimeMs, String runtimeId, String runtimeMode)
            implements RuntimeMetricsProvider {
        @Override
        public Long getUptimeMs() {
            return uptimeMs;
        }

        @Override
        public String getRuntimeId() {
            return runtimeId;
        }

        @Override
        public String getRuntimeMode() {
            return runtimeMode;
        }
    }
}
