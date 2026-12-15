package com.polyglotmesh.webflux.dto;

import java.util.Map;

/**
 * Response payload for {@code POST /api/data/execute} (and {@code /api/v1/data/execute}),
 * returning GraalVM execution telemetry alongside the in-memory mutated Java Map.
 */
public class DataExecutionResponse {

    private ExecutionSummary execution;
    private Map<String, Object> mutatedData;

    public DataExecutionResponse() {
    }

    public DataExecutionResponse(ExecutionSummary execution, Map<String, Object> mutatedData) {
        this.execution = execution;
        this.mutatedData = mutatedData;
    }

    public ExecutionSummary getExecution() {
        return execution;
    }

    public void setExecution(ExecutionSummary execution) {
        this.execution = execution;
    }

    public Map<String, Object> getMutatedData() {
        return mutatedData;
    }

    public void setMutatedData(Map<String, Object> mutatedData) {
        this.mutatedData = mutatedData;
    }

    /**
     * Execution status summary matching the canonical {@code execution} sub-object contract.
     */
    public static class ExecutionSummary {

        private boolean success;
        private String language;
        private String output;
        private String error;
        private long executionTimeMs;

        public ExecutionSummary() {
        }

        public ExecutionSummary(boolean success, String language, String output,
                                String error, long executionTimeMs) {
            this.success = success;
            this.language = language;
            this.output = output;
            this.error = error;
            this.executionTimeMs = executionTimeMs;
        }

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getLanguage() {
            return language;
        }

        public void setLanguage(String language) {
            this.language = language;
        }

        public String getOutput() {
            return output;
        }

        public void setOutput(String output) {
            this.output = output;
        }

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }

        public long getExecutionTimeMs() {
            return executionTimeMs;
        }

        public void setExecutionTimeMs(long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
        }
    }
}
