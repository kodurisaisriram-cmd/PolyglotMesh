package com.polyglotmesh.webflux.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request payload for executing a comparative PolyglotMesh vs. REST benchmark.
 */
public class BenchmarkRequestDto {

    @NotBlank(message = "Language is required")
    @Pattern(
            regexp = "(?i)^(python|py|javascript|js)$",
            message = "Unsupported language. Currently supported languages: python, javascript (aliases: py, js)"
    )
    private String language;

    @NotBlank(message = "Code cannot be empty")
    @Size(max = 20000, message = "Code size exceeds maximum limit of 20000 characters")
    private String code;

    public BenchmarkRequestDto() {
    }

    public BenchmarkRequestDto(String language, String code) {
        this.language = language;
        this.code = code;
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

    @Override
    public String toString() {
        return "BenchmarkRequestDto{" +
                "language='" + language + '\'' +
                ", codeLength=" + (code != null ? code.length() : 0) +
                '}';
    }
}
