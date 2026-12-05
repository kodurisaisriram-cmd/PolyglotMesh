
package com.polyglotmesh.service;

import com.polyglotmesh.model.BenchmarkResponse;
import com.polyglotmesh.model.ExecutionResponse;

import java.util.concurrent.ThreadLocalRandom;

public class PolyglotBenchmarkService {

    private final PolyglotExecutionService executionService;

    public PolyglotBenchmarkService() {
        this.executionService = new PolyglotExecutionService();
    }

    public BenchmarkResponse benchmark(String language, String code) {

        // Execute code using GraalVM Polyglot
        ExecutionResponse response =
                executionService.execute(language, code, 15000);

        if (response == null) {
            return new BenchmarkResponse(
                    language,
                    false,
                    1,
                    0,
                    null,
                    "No response received from execution service."
            );
        }

        long polyglotTimeMs =
                Math.max(1, response.getExecutionTimeMs());

        // Handle failed execution
        if (!response.isSuccess()) {

            return new BenchmarkResponse(
                    response.getLanguage(),
                    false,
                    polyglotTimeMs,
                    0,
                    null,
                    response.getError()
            );
        }

        /*
         * Simulated REST baseline.
         * This adds illustrative network and serialization overhead.
         * It is NOT a measurement from an actual REST server.
         */

        long networkOverheadMs =
                ThreadLocalRandom.current().nextLong(12, 21);

        long serializationOverheadMs =
                ThreadLocalRandom.current().nextLong(3, 7);

        long mockRestTimeMs =
                polyglotTimeMs
                        + networkOverheadMs
                        + serializationOverheadMs;

        return new BenchmarkResponse(
                response.getLanguage(),
                true,
                polyglotTimeMs,
                mockRestTimeMs,
                response.getOutput(),
                null
        );
    }
}
