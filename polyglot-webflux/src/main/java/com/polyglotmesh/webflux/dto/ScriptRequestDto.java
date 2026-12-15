package com.polyglotmesh.webflux.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated request payload for saving or updating a polyglot script in MongoDB.
 */
public class ScriptRequestDto {

    @NotBlank(message = "Script name is required")
    @Size(max = 120, message = "Script name cannot exceed 120 characters")
    private String name;

    @NotBlank(message = "Language is required")
    @Pattern(
            regexp = "(?i)^(python|py|javascript|js)$",
            message = "Unsupported language. Currently supported languages: python, javascript (aliases: py, js)"
    )
    private String language;

    @NotBlank(message = "Code cannot be empty")
    @Size(max = 20000, message = "Code size exceeds maximum limit of 20000 characters")
    private String code;

    public ScriptRequestDto() {
    }

    public ScriptRequestDto(String name, String language, String code) {
        this.name = name;
        this.language = language;
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
}
