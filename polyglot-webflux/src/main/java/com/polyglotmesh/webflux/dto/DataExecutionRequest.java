package com.polyglotmesh.webflux.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request payload for {@code POST /api/data/execute} (and {@code /api/v1/data/execute}).
 * Binds an existing MongoDB product record into guest Python/JavaScript memory without JSON serialization.
 */
public class DataExecutionRequest {

    @NotBlank(message = "Product ID is required")
    private String productId;

    @NotBlank(message = "Language is required")
    @Pattern(
            regexp = "(?i)^(python|py|javascript|js)$",
            message = "Unsupported language. Currently supported languages: python, javascript (aliases: py, js)"
    )
    private String language;

    @NotBlank(message = "Code cannot be empty")
    @Size(max = 20000, message = "Code size exceeds maximum limit of 20000 characters")
    private String code;

    @Min(value = 100, message = "Timeout must be at least 100 ms")
    @Max(value = 30000, message = "Timeout cannot exceed 30000 ms (30 seconds)")
    private Long timeoutMs = 10000L;

    public DataExecutionRequest() {
    }

    public DataExecutionRequest(String productId, String language, String code) {
        this(productId, language, code, 10000L);
    }

    public DataExecutionRequest(String productId, String language, String code, Long timeoutMs) {
        this.productId = productId;
        this.language = language;
        this.code = code;
        this.timeoutMs = (timeoutMs != null) ? timeoutMs : 10000L;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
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

    public Long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Long timeoutMs) {
        this.timeoutMs = (timeoutMs != null) ? timeoutMs : 10000L;
    }
}
