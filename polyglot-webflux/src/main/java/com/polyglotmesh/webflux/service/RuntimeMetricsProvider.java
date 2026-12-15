package com.polyglotmesh.webflux.service;

import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;

/**
 * Abstraction for reading runtime identification and process uptime safely across
 * both standard HotSpot/GraalVM JVMs and GraalVM Native Image binaries.
 */
public interface RuntimeMetricsProvider {

    /**
     * Returns live runtime uptime in milliseconds, or {@code null} if unsupported.
     */
    Long getUptimeMs();

    /**
     * Returns runtime identifier (e.g., {@code pid@hostname} from RuntimeMXBean), or a fallback string.
     */
    String getRuntimeId();

    /**
     * Returns {@code "NATIVE_IMAGE"} when running inside a GraalVM Native Image binary, else {@code "JVM"}.
     */
    String getRuntimeMode();

    /**
     * Default implementation backed by {@link ManagementFactory#getRuntimeMXBean()}.
     */
    @Component
    class JvmRuntimeMetricsProvider implements RuntimeMetricsProvider {

        @Override
        public Long getUptimeMs() {
            try {
                return Math.max(0L, ManagementFactory.getRuntimeMXBean().getUptime());
            } catch (RuntimeException | LinkageError ex) {
                return null;
            }
        }

        @Override
        public String getRuntimeId() {
            try {
                String name = ManagementFactory.getRuntimeMXBean().getName();
                return (name != null && !name.isBlank()) ? name : "unknown";
            } catch (RuntimeException | LinkageError ex) {
                return "unavailable";
            }
        }

        @Override
        public String getRuntimeMode() {
            String imageCode = System.getProperty("org.graalvm.nativeimage.imagecode");
            return (imageCode != null && !imageCode.isBlank()) ? "NATIVE_IMAGE" : "JVM";
        }
    }
}
