package com.polyglotmesh.model;

import java.time.Instant;

/**
 * Represents a saved polyglot script matching the "scripts" database schema:
 * id, name, language, code, createdAt, updatedAt.
 */
public class PolyglotScript {
    private String id;
    private String name;
    private String language;
    private String code;
    private Instant createdAt;
    private Instant updatedAt;

    public PolyglotScript() {}

    public PolyglotScript(String id, String name, String language, String code,
                          Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.language = language;
        this.code = code;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}