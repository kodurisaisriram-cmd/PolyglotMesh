package com.polyglotmesh.webflux.config;

import com.polyglotmesh.model.BenchmarkResponse;
import com.polyglotmesh.model.ConcurrentBenchmarkResult;
import com.polyglotmesh.service.ConcurrentBenchmarkService;
import com.polyglotmesh.service.PolyglotBenchmarkService;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.WebfluxApplication;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.service.BenchmarkEngineGateway;
import com.polyglotmesh.webflux.service.ConcurrentBenchmarkGateway;
import com.polyglotmesh.webflux.service.ReflectiveConcurrentBenchmarkGateway;
import com.polyglotmesh.webflux.service.RuntimeMetricsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Spring configuration registering Aakash's {@code polyglot-engine} services directly
 * as Spring-managed beans alongside bounded Reactor execution/benchmark schedulers.
 */
@Configuration
public class EngineConfig {

    private static final Logger log = LoggerFactory.getLogger(EngineConfig.class);

    @Bean
    public PolyglotExecutionService polyglotExecutionService() {
        log.info("Initializing managed GraalVM PolyglotExecutionService bean");
        return new PolyglotExecutionService();
    }

    @Bean
    public PolyglotBenchmarkService polyglotBenchmarkService() {
        log.info("Initializing managed GraalVM PolyglotBenchmarkService bean");
        return new PolyglotBenchmarkService();
    }

    @Bean
    public ConcurrentBenchmarkService concurrentBenchmarkService(PolyglotExecutionService polyglotExecutionService) {
        log.info("Initializing managed GraalVM ConcurrentBenchmarkService bean");
        return new ConcurrentBenchmarkService(polyglotExecutionService);
    }

    @Bean
    public com.polyglotmesh.service.StartupMetricsService engineStartupMetricsService(
            RuntimeMetricsProvider runtimeMetricsProvider,
            PolyglotExecutionService polyglotExecutionService) {
        long initTimeMs = Math.max(0L, TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - WebfluxApplication.getProcessLaunchNanos()));
        long startEpochMs = WebfluxApplication.getProcessLaunchInstant().toEpochMilli();
        String mode = runtimeMetricsProvider.getRuntimeMode() + "-GRAALVM-21";
        log.info("Initializing managed GraalVM StartupMetricsService bean [mode={}, initMs={}]", mode, initTimeMs);
        return new com.polyglotmesh.service.StartupMetricsService(startEpochMs, initTimeMs, mode);
    }

    @Bean
    public BenchmarkEngineGateway benchmarkEngineGateway(PolyglotBenchmarkService benchmarkService) {
        log.info("Wiring direct BenchmarkEngineGateway to managed PolyglotBenchmarkService");
        return new DirectBenchmarkEngineGateway(benchmarkService);
    }

    @Bean
    public ConcurrentBenchmarkGateway concurrentBenchmarkGateway(
            ConcurrentBenchmarkService concurrentService,
            PolyglotExecutionService polyglotExecutionService) {
        log.info("Wiring direct ConcurrentBenchmarkGateway to managed ConcurrentBenchmarkService");
        return new DirectConcurrentBenchmarkGateway(concurrentService, polyglotExecutionService);
    }

    @Bean(destroyMethod = "dispose")
    public Scheduler polyglotBenchmarkScheduler(PolyglotEngineProperties properties) {
        log.info("Initializing bounded benchmark scheduler (threads: {}, queue: {})",
                properties.getThreadPoolSize(), properties.getTaskQueueCapacity());
        return Schedulers.newBoundedElastic(
                properties.getThreadPoolSize(),
                properties.getTaskQueueCapacity(),
                "polyglot-benchmark-worker"
        );
    }

    private static final class DirectBenchmarkEngineGateway implements BenchmarkEngineGateway {

        private final PolyglotBenchmarkService delegate;

        private DirectBenchmarkEngineGateway(PolyglotBenchmarkService delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean isAvailable() {
            return delegate != null;
        }

        @Override
        public BenchmarkResponseDto benchmark(String engineLanguageId, String code) {
            BenchmarkResponse raw = delegate.benchmark(engineLanguageId, code);
            if (raw == null) {
                return new BenchmarkResponseDto(
                        engineLanguageId, false, 0L, 0L, 0.0, 0L, "",
                        "No response received from PolyglotBenchmarkService"
                );
            }
            return new BenchmarkResponseDto(
                    raw.getLanguage(),
                    raw.isSuccess(),
                    raw.getPolyglotTimeMs(),
                    raw.getMockRestTimeMs(),
                    raw.getSpeedupRatio(),
                    raw.getLatencySavedMs(),
                    raw.getOutput() != null ? raw.getOutput() : "",
                    raw.getError()
            );
        }
    }

    private static final class DirectConcurrentBenchmarkGateway implements ConcurrentBenchmarkGateway {

        private final ConcurrentBenchmarkService delegate;
        private final PolyglotExecutionService warmupEngine;
        private final AtomicBoolean runtimesInitialized = new AtomicBoolean(false);

        private DirectConcurrentBenchmarkGateway(
                ConcurrentBenchmarkService delegate,
                PolyglotExecutionService warmupEngine) {
            this.delegate = delegate;
            this.warmupEngine = warmupEngine;
        }

        @Override
        public boolean isEngineServiceAvailable() {
            return delegate != null;
        }

        @Override
        public ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks) {
            ensureRuntimesInitializedOnce();
            ConcurrentBenchmarkResult raw = delegate.runConcurrencyTest(tasks);
            if (raw == null) {
                throw new IllegalStateException("ConcurrentBenchmarkService.runConcurrencyTest returned null");
            }
            return new ConcurrentBenchmarkResponseDto(
                    raw.getTotalRequests(),
                    raw.getSuccessfulRequests(),
                    raw.getFailedRequests(),
                    raw.getTotalWallClockTimeMs(),
                    raw.getAverageLatencyMs(),
                    raw.getRequestsPerSecond(),
                    ReflectiveConcurrentBenchmarkGateway.SOURCE_ENGINE_SERVICE
            );
        }

        /**
         * Pre-loads Truffle language classes lazily on the first concurrency run so
         * simultaneous virtual threads in ConcurrentBenchmarkService do not hit its fixed 10s timeout.
         */
        private void ensureRuntimesInitializedOnce() {
            if (warmupEngine != null && runtimesInitialized.compareAndSet(false, true)) {
                try {
                    warmupEngine.execute("python", "1 + 1", 25000);
                    warmupEngine.execute("js", "1 + 1;", 25000);
                } catch (RuntimeException ex) {
                    log.debug("Optional runtime warmup skipped: {}", ex.getMessage());
                }
            }
        }
    }
}
