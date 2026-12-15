package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.ScriptRequestDto;
import com.polyglotmesh.webflux.exception.ResourceNotFoundException;
import com.polyglotmesh.webflux.model.ScriptDocument;
import com.polyglotmesh.webflux.repository.ScriptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Purely reactive service managing saved script persistence in MongoDB {@code scripts}.
 */
@Service
public class ScriptService {

    private static final Logger log = LoggerFactory.getLogger(ScriptService.class);

    private final ScriptRepository scriptRepository;
    private final LanguageService languageService;

    public ScriptService(ScriptRepository scriptRepository, LanguageService languageService) {
        this.scriptRepository = scriptRepository;
        this.languageService = languageService;
    }

    public Mono<ScriptDocument> createScript(ScriptRequestDto request) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String normalizedLanguage = languageService.normalize(request.getLanguage());
        ScriptDocument document = new ScriptDocument(
                null,
                request.getName().trim(),
                normalizedLanguage,
                request.getCode(),
                now,
                now
        );
        log.info("Creating script '{}' (language: '{}')", document.getName(), document.getLanguage());
        return scriptRepository.save(document);
    }

    public Flux<ScriptDocument> getAllScripts() {
        return scriptRepository.findAllByOrderByUpdatedAtDesc();
    }

    public Mono<ScriptDocument> getScriptById(String id) {
        String cleanId = validateId(id);
        return scriptRepository.findById(cleanId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + cleanId)));
    }

    public Mono<ScriptDocument> updateScript(String id, ScriptRequestDto request) {
        String cleanId = validateId(id);
        String normalizedLanguage = languageService.normalize(request.getLanguage());
        return scriptRepository.findById(cleanId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + cleanId)))
                .flatMap(existing -> {
                    Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
                    if (existing.getCreatedAt() == null) {
                        existing.setCreatedAt(now);
                    }
                    existing.setName(request.getName().trim());
                    existing.setLanguage(normalizedLanguage);
                    existing.setCode(request.getCode());
                    existing.setUpdatedAt(now);
                    log.info("Updating script '{}' (id: '{}')", existing.getName(), existing.getId());
                    return scriptRepository.save(existing);
                });
    }

    public Mono<Void> deleteScript(String id) {
        String cleanId = validateId(id);
        return scriptRepository.findById(cleanId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Script not found with id: " + cleanId)))
                .flatMap(existing -> {
                    log.info("Deleting script '{}' (id: '{}')", existing.getName(), existing.getId());
                    return scriptRepository.delete(existing);
                });
    }

    private String validateId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Script ID must not be empty");
        }
        return id.trim();
    }
}
