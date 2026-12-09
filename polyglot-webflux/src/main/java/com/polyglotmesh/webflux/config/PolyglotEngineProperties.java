package com.polyglotmesh.webflux.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Strongly-typed configuration properties for the PolyglotMesh execution engine.
 * Maps to the "polyglot.engine" configuration namespace in application.yml.
 */
@Component
@ConfigurationProperties(prefix = "polyglot.engine")
public class PolyglotEngineProperties {

    public static final long DEFAULT_TIMEOUT_MS = 10000L;
    public static final long MIN_TIMEOUT_MS = 100L;
    public static final long MAX_TIMEOUT_MS = 30000L;
    public static final int MAX_CODE_LENGTH = 20000;
    public static final int DEFAULT_THREAD_POOL_SIZE = 10;
    public static final int DEFAULT_TASK_QUEUE_CAPACITY = 100;
    public static final int DEFAULT_CONCURRENCY_TASKS = 10;
    public static final int MIN_CONCURRENCY_TASKS = 1;
    public static final int MAX_CONCURRENCY_TASKS = 50;
    public static final int DEFAULT_MAX_CONCURRENT_BENCHMARKS = 2;
    public static final long DEFAULT_CONCURRENCY_TASK_TIMEOUT_MS = 25000L;

    private long defaultTimeoutMs = DEFAULT_TIMEOUT_MS;
    private long minTimeoutMs = MIN_TIMEOUT_MS;
    private long maxTimeoutMs = MAX_TIMEOUT_MS;
    private int maxCodeLength = MAX_CODE_LENGTH;
    private int threadPoolSize = DEFAULT_THREAD_POOL_SIZE;
    private int taskQueueCapacity = DEFAULT_TASK_QUEUE_CAPACITY;
    private int defaultConcurrencyTasks = DEFAULT_CONCURRENCY_TASKS;
    private int minConcurrencyTasks = MIN_CONCURRENCY_TASKS;
    private int maxConcurrencyTasks = MAX_CONCURRENCY_TASKS;
    private int maxConcurrentBenchmarks = DEFAULT_MAX_CONCURRENT_BENCHMARKS;
    private long concurrencyTaskTimeoutMs = DEFAULT_CONCURRENCY_TASK_TIMEOUT_MS;
    private List<String> supportedLanguages = new ArrayList<>(List.of("python", "javascript"));

    public PolyglotEngineProperties() {
    }

    public int getThreadPoolSize() {
        return threadPoolSize;
    }

    public void setThreadPoolSize(int threadPoolSize) {
        this.threadPoolSize = threadPoolSize;
    }

    public int getTaskQueueCapacity() {
        return taskQueueCapacity;
    }

    public void setTaskQueueCapacity(int taskQueueCapacity) {
        this.taskQueueCapacity = taskQueueCapacity;
    }

    public long getDefaultTimeoutMs() {
        return defaultTimeoutMs;
    }

    public void setDefaultTimeoutMs(long defaultTimeoutMs) {
        this.defaultTimeoutMs = defaultTimeoutMs;
    }

    public long getMinTimeoutMs() {
        return minTimeoutMs;
    }

    public void setMinTimeoutMs(long minTimeoutMs) {
        this.minTimeoutMs = minTimeoutMs;
    }

    public long getMaxTimeoutMs() {
        return maxTimeoutMs;
    }

    public void setMaxTimeoutMs(long maxTimeoutMs) {
        this.maxTimeoutMs = maxTimeoutMs;
    }

    public int getMaxCodeLength() {
        return maxCodeLength;
    }

    public void setMaxCodeLength(int maxCodeLength) {
        this.maxCodeLength = maxCodeLength;
    }

    public List<String> getSupportedLanguages() {
        return supportedLanguages;
    }

    public void setSupportedLanguages(List<String> supportedLanguages) {
        this.supportedLanguages = supportedLanguages;
    }

    public int getDefaultConcurrencyTasks() {
        return defaultConcurrencyTasks;
    }

    public void setDefaultConcurrencyTasks(int defaultConcurrencyTasks) {
        this.defaultConcurrencyTasks = defaultConcurrencyTasks;
    }

    public int getMinConcurrencyTasks() {
        return minConcurrencyTasks;
    }

    public void setMinConcurrencyTasks(int minConcurrencyTasks) {
        this.minConcurrencyTasks = minConcurrencyTasks;
    }

    public int getMaxConcurrencyTasks() {
        return maxConcurrencyTasks;
    }

    public void setMaxConcurrencyTasks(int maxConcurrencyTasks) {
        this.maxConcurrencyTasks = maxConcurrencyTasks;
    }

    public int getMaxConcurrentBenchmarks() {
        return maxConcurrentBenchmarks;
    }

    public void setMaxConcurrentBenchmarks(int maxConcurrentBenchmarks) {
        this.maxConcurrentBenchmarks = maxConcurrentBenchmarks;
    }

    public long getConcurrencyTaskTimeoutMs() {
        return concurrencyTaskTimeoutMs;
    }

    public void setConcurrencyTaskTimeoutMs(long concurrencyTaskTimeoutMs) {
        this.concurrencyTaskTimeoutMs = concurrencyTaskTimeoutMs;
    }
}
