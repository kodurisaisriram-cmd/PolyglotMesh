package com.polyglotmesh.webflux.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Data Transfer Object representing the result of a code execution.
 * Compatible with com.polyglotmesh.model.ExecutionResponse from polyglot-engine.
 */
public class ExecutionResponseDto {

    private boolean success;
    private String language;
    private String output;
    private String error;
    private long executionTimeMs;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Map<String, Object> contextData;

    public ExecutionResponseDto() {
    }

    public ExecutionResponseDto(boolean success, String language, String output, String error, long executionTimeMs) {
        this(success, language, output, error, executionTimeMs, null);
    }

    public ExecutionResponseDto(boolean success, String language, String output, String error,
                                long executionTimeMs, Map<String, Object> contextData) {
        this.success = success;
        this.language = language;
        this.output = output;
        this.error = error;
        this.executionTimeMs = executionTimeMs;
        this.contextData = contextData;
    }

    public static ExecutionResponseDto success(String language, String output, long executionTimeMs) {
        return new ExecutionResponseDto(true, language, output, null, executionTimeMs);
    }

    public static ExecutionResponseDto failure(String language, String error, long executionTimeMs) {
        return new ExecutionResponseDto(false, language, null, error, executionTimeMs);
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

    public Map<String, Object> getContextData() {
        return contextData;
    }

    public void setContextData(Map<String, Object> contextData) {
        this.contextData = contextData;
    }

    @Override
    public String toString() {
        return "ExecutionResponseDto{" +
                "success=" + success +
                ", language='" + language + '\'' +
                ", output='" + output + '\'' +
                ", error='" + error + '\'' +
                ", executionTimeMs=" + executionTimeMs +
                '}';
    }
}
