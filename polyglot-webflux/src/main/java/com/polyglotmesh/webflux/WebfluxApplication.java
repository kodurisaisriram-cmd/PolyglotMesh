package com.polyglotmesh.webflux;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.time.Instant;

/**
 * Main entry point for the PolyglotMesh Spring Boot WebFlux reactive backend.
 * Running on Oracle GraalVM JDK 21.
 */
@SpringBootApplication
public class WebfluxApplication {

    private static final long PROCESS_LAUNCH_NANOS = System.nanoTime();
    private static final Instant PROCESS_LAUNCH_INSTANT = Instant.now();

    public static void main(String[] args) {
        SpringApplication.run(WebfluxApplication.class, args);
    }

    public static long getProcessLaunchNanos() {
        return PROCESS_LAUNCH_NANOS;
    }

    public static Instant getProcessLaunchInstant() {
        return PROCESS_LAUNCH_INSTANT;
    }
}
