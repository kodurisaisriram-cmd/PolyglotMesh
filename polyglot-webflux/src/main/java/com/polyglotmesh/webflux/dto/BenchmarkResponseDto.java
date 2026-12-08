package com.polyglotmesh.webflux.dto;

/**
 * Data Transfer Object representing benchmark results returned by
 * POST /api/v1/benchmark and POST /api/benchmark.
 *
 * <p>Mirrors the fields exposed by {@code com.polyglotmesh.model.BenchmarkResponse}
 * in {@code polyglot-engine}.
 */
public class BenchmarkResponseDto {

    private String language;
    private boolean success;
    private long polyglotTimeMs;
    private long mockRestTimeMs;
    private double speedupRatio;
    private long latencySavedMs;
    private String output;
    private String error;

    public BenchmarkResponseDto() {
    }

    public BenchmarkResponseDto(String language,
                                boolean success,
                                long polyglotTimeMs,
                                long mockRestTimeMs,
                                double speedupRatio,
                                long latencySavedMs,
                                String output,
                                String error) {
        this.language = language;
        this.success = success;
        this.polyglotTimeMs = polyglotTimeMs;
        this.mockRestTimeMs = mockRestTimeMs;
        this.speedupRatio = speedupRatio;
        this.latencySavedMs = latencySavedMs;
        this.output = output;
        this.error = error;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public long getPolyglotTimeMs() {
        return polyglotTimeMs;
    }

    public void setPolyglotTimeMs(long polyglotTimeMs) {
        this.polyglotTimeMs = polyglotTimeMs;
    }

    public long getMockRestTimeMs() {
        return mockRestTimeMs;
    }

    public void setMockRestTimeMs(long mockRestTimeMs) {
        this.mockRestTimeMs = mockRestTimeMs;
    }

    public double getSpeedupRatio() {
        return speedupRatio;
    }

    public void setSpeedupRatio(double speedupRatio) {
        this.speedupRatio = speedupRatio;
    }

    public long getLatencySavedMs() {
        return latencySavedMs;
    }

    public void setLatencySavedMs(long latencySavedMs) {
        this.latencySavedMs = latencySavedMs;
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
}
