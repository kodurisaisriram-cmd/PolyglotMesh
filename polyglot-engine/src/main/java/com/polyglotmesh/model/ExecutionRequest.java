
package com.polyglotmesh.model;

public class ExecutionRequest {

    private String language;
    private String code;

    // Default timeout: 10 seconds
    private long timeoutMs = 10000;

    public ExecutionRequest() {
    }

    public ExecutionRequest(String language, String code) {
        this.language = language;
        this.code = code;
        this.timeoutMs = 10000;
    }

    public ExecutionRequest(
            String language,
            String code,
            long timeoutMs) {

        this.language = language;
        this.code = code;
        setTimeoutMs(timeoutMs);
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {

        if (timeoutMs <= 0) {
            this.timeoutMs = 10000;
        } else if (timeoutMs > 60000) {
            this.timeoutMs = 60000;
        } else {
            this.timeoutMs = timeoutMs;
        }
    }

    @Override
    public String toString() {
        return "ExecutionRequest{" +
                "language='" + language + '\'' +
                ", timeoutMs=" + timeoutMs +
                '}';
    }
}