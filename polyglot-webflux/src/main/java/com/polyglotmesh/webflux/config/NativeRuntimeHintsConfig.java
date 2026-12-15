package com.polyglotmesh.webflux.config;

import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;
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
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.ReflectionHints;
import org.springframework.aot.hint.ResourceHints;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Spring Boot AOT and GraalVM Native Image runtime hints configuration for {@code polyglot-webflux}.
 *
 * <p>Combines {@link RegisterReflectionForBinding} for WebFlux DTOs, MongoDB documents, and core
 * engine models with narrow {@link RuntimeHintsRegistrar} rules for reflective bridges and
 * compatible GraalVM Polyglot metadata (avoiding overly broad agent-extracted JDK permissions).
 */
@Configuration(proxyBeanMethods = false)
@RegisterReflectionForBinding({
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
})
@ImportRuntimeHints(NativeRuntimeHintsConfig.PolyglotRuntimeHints.class)
public class NativeRuntimeHintsConfig {

    /**
     * Registers narrow reflection and resource hints required by the WebFlux-to-GraalVM bridge
     * and approved engine metadata without introducing broad reflection over JDK internals.
     */
    public static class PolyglotRuntimeHints implements RuntimeHintsRegistrar {

        static final List<String> REQUIRED_ENGINE_SERVICES = List.of(
                "com.polyglotmesh.service.PolyglotExecutionService"
        );

        static final List<String> REQUIRED_ENGINE_MODELS = List.of(
                "com.polyglotmesh.model.ExecutionRequest",
                "com.polyglotmesh.model.ExecutionResponse"
        );

        static final List<String> OPTIONAL_ENGINE_SERVICES = List.of(
                "com.polyglotmesh.service.PolyglotBenchmarkService",
                "com.polyglotmesh.service.ConcurrentBenchmarkService",
                "com.polyglotmesh.service.StartupMetricsService",
                "com.polyglotmesh.service.ProductDataBindingService"
        );

        static final List<String> OPTIONAL_ENGINE_MODELS = List.of(
                "com.polyglotmesh.model.BenchmarkResponse",
                "com.polyglotmesh.model.ConcurrentBenchmarkResult",
                "com.polyglotmesh.model.StartupMetrics",
                "com.polyglotmesh.model.ProductRecord"
        );

        static final List<String> POLYGLOT_ACCESS_CLASSES = List.of(
                "org.graalvm.polyglot.io.IOHelper",
                "org.graalvm.polyglot.management.Management"
        );

        static final List<String> SERVICE_RESOURCE_PATTERNS = List.of(
                "META-INF/services/org.graalvm.polyglot.*",
                "META-INF/services/com.oracle.truffle.*",
                "META-INF/graalvm/*"
        );

        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            ClassLoader effectiveLoader = (classLoader != null)
                    ? classLoader
                    : NativeRuntimeHintsConfig.class.getClassLoader();
            ReflectionHints reflection = hints.reflection();
            ResourceHints resources = hints.resources();

            registerTypeGroup(reflection, effectiveLoader, REQUIRED_ENGINE_SERVICES,
                    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS,
                    MemberCategory.INVOKE_PUBLIC_METHODS);

            registerTypeGroup(reflection, effectiveLoader, REQUIRED_ENGINE_MODELS,
                    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS,
                    MemberCategory.INVOKE_PUBLIC_METHODS,
                    MemberCategory.DECLARED_FIELDS);

            // Registered conditionally so AOT succeeds on develop while auto-enabling post-merge
            registerTypeGroup(reflection, effectiveLoader, OPTIONAL_ENGINE_SERVICES,
                    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS,
                    MemberCategory.INVOKE_PUBLIC_METHODS);

            registerTypeGroup(reflection, effectiveLoader, OPTIONAL_ENGINE_MODELS,
                    MemberCategory.INVOKE_PUBLIC_CONSTRUCTORS,
                    MemberCategory.INVOKE_PUBLIC_METHODS,
                    MemberCategory.DECLARED_FIELDS);

            // Targeted ACCESS field hints verified from polyglot-engine native metadata audit
            registerPolyglotAccessFields(reflection, effectiveLoader);

            for (String pattern : SERVICE_RESOURCE_PATTERNS) {
                resources.registerPattern(pattern);
            }
        }

        private void registerTypeGroup(ReflectionHints reflection,
                                       ClassLoader classLoader,
                                       List<String> classNames,
                                       MemberCategory... categories) {
            for (String className : classNames) {
                reflection.registerTypeIfPresent(classLoader, className, categories);
            }
        }

        private void registerPolyglotAccessFields(ReflectionHints reflection, ClassLoader classLoader) {
            for (String className : POLYGLOT_ACCESS_CLASSES) {
                if (!ClassUtils.isPresent(className, classLoader)) {
                    continue;
                }
                Class<?> resolved = ClassUtils.resolveClassName(className, classLoader);
                Field accessField = ReflectionUtils.findField(resolved, "ACCESS");
                if (accessField != null) {
                    reflection.registerField(accessField);
                }
            }
        }
    }
}
