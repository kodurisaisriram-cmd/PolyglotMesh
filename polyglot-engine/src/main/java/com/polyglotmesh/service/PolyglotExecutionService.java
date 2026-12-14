
package com.polyglotmesh.service;

import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public class PolyglotExecutionService {

    private static final long DEFAULT_TIMEOUT_MS = 10000;
    private static final long MAX_TIMEOUT_MS = 60000;

    /*
     * Shared daemon watchdog:
     * - Avoids creating a new thread pool for every service instance.
     * - Daemon threads do not prevent application shutdown.
     */
    private static final ScheduledExecutorService WATCHDOG =
            Executors.newScheduledThreadPool(2, new ThreadFactory() {

                private int threadNumber = 1;

                @Override
                public synchronized Thread newThread(Runnable task) {
                    Thread thread = new Thread(
                            task,
                            "polyglot-watchdog-" + threadNumber++
                    );
                    thread.setDaemon(true);
                    return thread;
                }
            });

    public ExecutionResponse execute(ExecutionRequest request) {

        if (request == null) {
            return new ExecutionResponse(
                    false,
                    null,
                    null,
                    "ExecutionRequest cannot be null",
                    0
            );
        }

        return execute(
                request.getLanguage(),
                request.getCode(),
                request.getTimeoutMs()
        );
    }

    public ExecutionResponse execute(String language, String code) {
        return execute(language, code, DEFAULT_TIMEOUT_MS);
    }

    public ExecutionResponse execute(
            String language,
            String code,
            long timeoutMs
    ) {
        return executeWithData(language, code, null, timeoutMs);
    }

    /**
     * Executes guest-language code with optional in-memory data bindings.
     *
     * The Java Map is exposed to the guest language as contextData.
     *
     * IMPORTANT:
     * HostAccess.ALL is intended only for trusted code.
     * It is not a secure sandbox for arbitrary user-submitted code.
     */
    public ExecutionResponse executeWithData(
            String language,
            String code,
            Map<String, Object> dataBindings,
            long timeoutMs
    ) {

        long startTime = System.nanoTime();

        String langId = normalizeLanguage(language);

        if (langId == null) {
            return failure(
                    language,
                    "Unsupported language: '" + language
                            + "'. Supported: python, js",
                    startTime
            );
        }

        if (code == null || code.trim().isEmpty()) {
            return failure(
                    langId,
                    "Code cannot be empty",
                    startTime
            );
        }

        // Keep timeout consistent with ExecutionRequest.
        long effectiveTimeout = normalizeTimeout(timeoutMs);

        ByteArrayOutputStream capturedOutput =
                new ByteArrayOutputStream();

        Context context = null;
        ScheduledFuture<?> cancelTask = null;

        try {

            context = Context.newBuilder(langId)
                    .out(capturedOutput)
                    .err(capturedOutput)
                    .allowIO(false)
                    .allowNativeAccess(false)
                    .allowCreateProcess(false)
                    .allowCreateThread(false)
                    .allowHostAccess(HostAccess.ALL)
                    .build();

            // Share Java data with Python or JavaScript.
            if (dataBindings != null) {
                context.getBindings(langId)
                        .putMember("contextData", dataBindings);
            }

            final Context executionContext = context;

            // Forcefully close the context if execution exceeds timeout.
            cancelTask = WATCHDOG.schedule(
                    () -> executionContext.close(true),
                    effectiveTimeout,
                    TimeUnit.MILLISECONDS
            );

            Value evalResult = context.eval(langId, code);

            String stdoutOutput =
                    capturedOutput.toString(StandardCharsets.UTF_8).trim();

            String finalOutput;

            if (!stdoutOutput.isEmpty()) {
                finalOutput = stdoutOutput;
            } else if (evalResult != null && !evalResult.isNull()) {
                finalOutput = evalResult.toString();
            } else {
                finalOutput = "";
            }

            return new ExecutionResponse(
                    true,
                    langId,
                    finalOutput,
                    null,
                    elapsedTimeMs(startTime)
            );

        } catch (PolyglotException pe) {

            String message = pe.getMessage() == null
                    ? "Unknown Polyglot execution error"
                    : pe.getMessage();

            String errorMessage;

            if (pe.isCancelled()) {

                errorMessage = String.format(
                        "[TIMEOUT ERROR] Execution exceeded the time limit of %d ms.",
                        effectiveTimeout
                );

            } else if (isSecurityRelated(message)) {

                errorMessage =
                        "[SECURITY SANDBOX BLOCKED] " + message;

            } else if (pe.isSyntaxError()) {

                errorMessage = "[Syntax Error] " + message;

            } else if (pe.isGuestException()) {

                errorMessage = "[Runtime Error] " + message;

            } else {

                errorMessage = "[Execution Error] " + message;
            }

            return new ExecutionResponse(
                    false,
                    langId,
                    null,
                    errorMessage,
                    elapsedTimeMs(startTime)
            );

        } catch (Exception e) {

            String message = e.getMessage() == null
                    ? e.getClass().getSimpleName()
                    : e.getMessage();

            return new ExecutionResponse(
                    false,
                    langId,
                    null,
                    "[Internal Error] " + message,
                    elapsedTimeMs(startTime)
            );

        } finally {

            // Cancel the watchdog after execution finishes.
            if (cancelTask != null) {
                cancelTask.cancel(false);
            }

            // Release the Polyglot context.
            if (context != null) {
                try {
                    context.close(true);
                } catch (Exception ignored) {
                    // Context may already have been closed by the watchdog.
                }
            }
        }
    }

    private String normalizeLanguage(String language) {

        if (language == null) {
            return null;
        }

        String clean = language.trim().toLowerCase(Locale.ROOT);

        if (clean.equals("python") || clean.equals("py")) {
            return "python";
        }

        if (clean.equals("javascript") || clean.equals("js")) {
            return "js";
        }

        return null;
    }

    private long normalizeTimeout(long timeoutMs) {

        if (timeoutMs <= 0) {
            return DEFAULT_TIMEOUT_MS;
        }

        return Math.min(timeoutMs, MAX_TIMEOUT_MS);
    }

    private long elapsedTimeMs(long startTime) {

        return TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - startTime
        );
    }

    private boolean isSecurityRelated(String message) {

        String clean = message.toLowerCase(Locale.ROOT);

        return clean.contains("denied")
                || clean.contains("permission")
                || clean.contains("operation not permitted")
                || clean.contains("security");
    }

    private ExecutionResponse failure(
            String language,
            String error,
            long startTime
    ) {

        return new ExecutionResponse(
                false,
                language,
                null,
                error,
                elapsedTimeMs(startTime)
        );
    }
}
