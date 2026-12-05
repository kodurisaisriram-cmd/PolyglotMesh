
package com.polyglotmesh.model;

public class BenchmarkResponse {

    private String language;
    private boolean success;

    private long polyglotTimeMs;
    private long mockRestTimeMs;

    private double speedupRatio;
    private long latencySavedMs;

    private String output;
    private String error;

    public BenchmarkResponse() {
    }

    // Backward-compatible constructor
    public BenchmarkResponse(
            String language,
            long polyglotTimeMs,
            long mockRestTimeMs,
            String output) {

        this(
                language,
                true,
                polyglotTimeMs,
                mockRestTimeMs,
                output,
                null
        );
    }

    // Full constructor
    public BenchmarkResponse(
            String language,
            boolean success,
            long polyglotTimeMs,
            long mockRestTimeMs,
            String output,
            String error) {

        this.language = language;
        this.success = success;

        this.polyglotTimeMs = Math.max(1, polyglotTimeMs);
        this.mockRestTimeMs = Math.max(0, mockRestTimeMs);

        this.output = output;
        this.error = error;

        if (success) {
            this.speedupRatio = this.mockRestTimeMs > 0
                    ? Math.round(
                            ((double) this.mockRestTimeMs
                                    / this.polyglotTimeMs) * 10.0
                    ) / 10.0
                    : 0.0;

            this.latencySavedMs = Math.max(
                    0,
                    this.mockRestTimeMs - this.polyglotTimeMs
            );
        } else {
            this.speedupRatio = 0.0;
            this.latencySavedMs = 0;
        }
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

        if (!success) {
            this.speedupRatio = 0.0;
            this.latencySavedMs = 0;
        }
    }

    public long getPolyglotTimeMs() {
        return polyglotTimeMs;
    }

    public void setPolyglotTimeMs(long polyglotTimeMs) {
        this.polyglotTimeMs = Math.max(1, polyglotTimeMs);
        calculateMetrics();
    }

    public long getMockRestTimeMs() {
        return mockRestTimeMs;
    }

    public void setMockRestTimeMs(long mockRestTimeMs) {
        this.mockRestTimeMs = Math.max(0, mockRestTimeMs);
        calculateMetrics();
    }

    public double getSpeedupRatio() {
        return speedupRatio;
    }

    public void setSpeedupRatio(double speedupRatio) {
        this.speedupRatio = success
                ? Math.max(0, speedupRatio)
                : 0.0;
    }

    public long getLatencySavedMs() {
        return latencySavedMs;
    }

    public void setLatencySavedMs(long latencySavedMs) {
        this.latencySavedMs = success
                ? Math.max(0, latencySavedMs)
                : 0;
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

    private void calculateMetrics() {

        if (success) {
            speedupRatio = mockRestTimeMs > 0
                    ? Math.round(
                            ((double) mockRestTimeMs
                                    / polyglotTimeMs) * 10.0
                    ) / 10.0
                    : 0.0;

            latencySavedMs = Math.max(
                    0,
                    mockRestTimeMs - polyglotTimeMs
            );
        } else {
            speedupRatio = 0.0;
            latencySavedMs = 0;
        }
    }

    @Override
    public String toString() {
        return "BenchmarkResponse{" +
                "language='" + language + '\'' +
                ", success=" + success +
                ", polyglotTimeMs=" + polyglotTimeMs +
                ", mockRestTimeMs=" + mockRestTimeMs +
                ", speedupRatio=" + speedupRatio +
                ", latencySavedMs=" + latencySavedMs +
                ", output='" + output + '\'' +
                ", error='" + error + '\'' +
                '}';
    }
}
