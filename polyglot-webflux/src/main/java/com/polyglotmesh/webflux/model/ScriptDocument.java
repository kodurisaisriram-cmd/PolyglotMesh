package com.polyglotmesh.webflux.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Reactive MongoDB document representing a saved Python or JavaScript script
 * stored in the {@code scripts} collection of the {@code polyglotmesh} database.
 */
@Document(collection = "scripts")
public class ScriptDocument {

    @Id
    private String id;
    private String name;
    private String language;
    private String code;
    private Instant createdAt;
    private Instant updatedAt;

    public ScriptDocument() {
    }

    public ScriptDocument(String id, String name, String language, String code,
                          Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.language = language;
        this.code = code;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "ScriptDocument{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", language='" + language + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
