
package com.polyglotmesh.model;

public class ExecutionResponse {

    private boolean success;
    private String language;
    private String output;
    private String error;
    private long executionTimeMs;

    public ExecutionResponse() {
    }

    public ExecutionResponse(
            boolean success,
            String language,
            String output,
            String error,
            long executionTimeMs) {

        this.success = success;
        this.language = language;
        this.output = output;
        this.error = error;
        this.executionTimeMs = Math.max(0, executionTimeMs);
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
        this.executionTimeMs = Math.max(0, executionTimeMs);
    }

    @Override
    public String toString() {

        return "ExecutionResponse{" +
                "success=" + success +
                ", language='" + language + '\'' +
                ", executionTimeMs=" + executionTimeMs +
                ", output='" + output + '\'' +
                ", error='" + error + '\'' +
                '}';
    }
}
