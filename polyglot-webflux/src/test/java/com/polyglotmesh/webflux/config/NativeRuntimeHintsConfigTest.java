package com.polyglotmesh.webflux.config;

import com.polyglotmesh.model.BenchmarkResponse;
import com.polyglotmesh.model.ConcurrentBenchmarkResult;
import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.service.ConcurrentBenchmarkService;
import com.polyglotmesh.service.PolyglotBenchmarkService;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.DataExecutionRequest;
import com.polyglotmesh.webflux.dto.DataExecutionResponse;
import com.polyglotmesh.webflux.dto.ErrorResponse;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import com.polyglotmesh.webflux.dto.HealthResponse;
import com.polyglotmesh.webflux.dto.LanguageInfoDto;
import com.polyglotmesh.webflux.dto.ScriptRequestDto;
import com.polyglotmesh.webflux.dto.StartupMetricsResponse;
import com.polyglotmesh.webflux.dto.SupportedLanguagesResponse;
import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.model.ScriptDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.TypeHint;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeRuntimeHintsConfigTest {

    @Test
    @DisplayName("RegisterReflectionForBinding covers all WebFlux DTOs, ProductDocument, and core engine models")
    void testRegisterReflectionForBindingAnnotation() {
        RegisterReflectionForBinding annotation =
                NativeRuntimeHintsConfig.class.getAnnotation(RegisterReflectionForBinding.class);
        assertNotNull(annotation);

        List<Class<?>> boundClasses = Arrays.asList(annotation.value());
        List<Class<?>> expectedClasses = List.of(
                ExecutionRequestDto.class,
                ExecutionResponseDto.class,
                BenchmarkRequestDto.class,
                BenchmarkResponseDto.class,
                ConcurrentBenchmarkResponseDto.class,
                StartupMetricsResponse.class,
                HealthResponse.class,
                LanguageInfoDto.class,
                SupportedLanguagesResponse.class,
                ErrorResponse.class,
                ProductDocument.class,
                ScriptDocument.class,
                ScriptRequestDto.class,
                DataExecutionRequest.class,
                DataExecutionResponse.class,
                DataExecutionResponse.ExecutionSummary.class,
                ExecutionRequest.class,
                ExecutionResponse.class
        );

        assertEquals(expectedClasses.size(), boundClasses.size());
        assertTrue(boundClasses.containsAll(expectedClasses));

        RuntimeHints hints = new RuntimeHints();
        new ReflectiveRuntimeHintsRegistrar().registerRuntimeHints(hints, NativeRuntimeHintsConfig.class);

        for (Class<?> expected : expectedClasses) {
            assertTrue(
                    RuntimeHintsPredicates.reflection().onType(expected).test(hints),
                    "Missing reflection binding hint for " + expected.getName()
            );
        }
    }

    @Test
    @DisplayName("PolyglotRuntimeHints registers narrow bridge reflection, Polyglot ACCESS fields, and service resources")
    void testPolyglotRuntimeHintsRegistration() throws Exception {
        RuntimeHints hints = new RuntimeHints();
        NativeRuntimeHintsConfig.PolyglotRuntimeHints registrar =
                new NativeRuntimeHintsConfig.PolyglotRuntimeHints();

        registrar.registerHints(hints, getClass().getClassLoader());

        // Bridge service requires constructor and public method invocation without broad field access
        assertTrue(RuntimeHintsPredicates.reflection().onType(PolyglotExecutionService.class).test(hints));
        assertTrue(RuntimeHintsPredicates.reflection()
                .onConstructor(PolyglotExecutionService.class.getDeclaredConstructor())
                .test(hints));
        assertTrue(RuntimeHintsPredicates.reflection()
                .onMethod(PolyglotExecutionService.class.getMethod("execute", ExecutionRequest.class))
                .test(hints));
        assertTrue(RuntimeHintsPredicates.reflection()
                .onMethod(PolyglotExecutionService.class.getMethod(
                        "executeWithData", String.class, String.class, java.util.Map.class, long.class))
                .test(hints));

        TypeHint engineServiceHint = hints.reflection().getTypeHint(PolyglotExecutionService.class);
        assertNotNull(engineServiceHint);
        assertFalse(engineServiceHint.getMemberCategories().contains(MemberCategory.DECLARED_FIELDS));
        assertFalse(engineServiceHint.getMemberCategories().contains(MemberCategory.INVOKE_DECLARED_METHODS));

        // ExecutionRequest constructor and getters needed by GraalVmExecutionBridgeService
        assertTrue(RuntimeHintsPredicates.reflection()
                .onConstructor(ExecutionRequest.class.getConstructor(String.class, String.class, long.class))
                .test(hints));
        assertTrue(RuntimeHintsPredicates.reflection()
                .onMethod(ExecutionResponse.class, "isSuccess")
                .test(hints));

        // Merged engine benchmark and concurrency types automatically activated
        assertTrue(RuntimeHintsPredicates.reflection().onType(BenchmarkResponse.class).test(hints));
        assertTrue(RuntimeHintsPredicates.reflection().onType(ConcurrentBenchmarkResult.class).test(hints));
        assertTrue(RuntimeHintsPredicates.reflection().onType(PolyglotBenchmarkService.class).test(hints));
        assertTrue(RuntimeHintsPredicates.reflection().onType(ConcurrentBenchmarkService.class).test(hints));

        // Approved narrow field hints extracted from polyglot-engine native metadata audit
        assertTrue(RuntimeHintsPredicates.reflection()
                .onField("org.graalvm.polyglot.io.IOHelper", "ACCESS")
                .test(hints));
        assertTrue(RuntimeHintsPredicates.reflection()
                .onField("org.graalvm.polyglot.management.Management", "ACCESS")
                .test(hints));

        // Approved Polyglot/Truffle resource patterns
        assertTrue(RuntimeHintsPredicates.resource()
                .forResource("META-INF/services/org.graalvm.polyglot.impl.AbstractPolyglotImpl")
                .test(hints));
        assertTrue(RuntimeHintsPredicates.resource()
                .forResource("META-INF/services/com.oracle.truffle.api.provider.TruffleLanguageProvider")
                .test(hints));
        assertTrue(RuntimeHintsPredicates.resource()
                .forResource("META-INF/graalvm/org.graalvm.polyglot/version")
                .test(hints));

        // Broad JDK agent entries from CLI tracing should NOT be copied into WebFlux hints
        assertNull(hints.reflection().getTypeHint(
                org.springframework.aot.hint.TypeReference.of("com.sun.management.HotSpotDiagnosticMXBean")));
        assertNull(hints.reflection().getTypeHint(
                org.springframework.aot.hint.TypeReference.of("org.bouncycastle.jcajce.provider.symmetric.AES$Mappings")));
    }
}
