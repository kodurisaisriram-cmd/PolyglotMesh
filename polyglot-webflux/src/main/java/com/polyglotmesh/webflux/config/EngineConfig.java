package com.polyglotmesh.webflux.config;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.service.BenchmarkEngineGateway;
import com.polyglotmesh.webflux.service.ConcurrentBenchmarkGateway;
import com.polyglotmesh.webflux.service.ReflectiveBenchmarkEngineGateway;
import com.polyglotmesh.webflux.service.ReflectiveConcurrentBenchmarkGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Spring configuration providing managed beans for available GraalVM engine services
 * and bounded reactive execution schedulers.
 *
 * <p>Note: {@code PolyglotExecutionService} is available on {@code develop} and registered directly.
 * {@code PolyglotBenchmarkService} and {@code ConcurrentBenchmarkService} remain unmerged on
 * {@code feature/backend-graalvm}; {@link #benchmarkEngineGateway(PolyglotExecutionService)}
 * prepares managed integration without duplicating engine classes.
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
    public BenchmarkEngineGateway benchmarkEngineGateway(PolyglotExecutionService polyglotExecutionService) {
        log.info("Initializing BenchmarkEngineGateway for PolyglotBenchmarkService integration");
        return new ReflectiveBenchmarkEngineGateway(polyglotExecutionService);
    }

    @Bean
    public ConcurrentBenchmarkGateway concurrentBenchmarkGateway(PolyglotExecutionService polyglotExecutionService) {
        log.info("Initializing ConcurrentBenchmarkGateway for ConcurrentBenchmarkService integration");
        return new ReflectiveConcurrentBenchmarkGateway(polyglotExecutionService);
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
}
