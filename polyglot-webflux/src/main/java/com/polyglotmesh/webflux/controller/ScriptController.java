package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.ScriptRequestDto;
import com.polyglotmesh.webflux.model.ScriptDocument;
import com.polyglotmesh.webflux.service.ScriptService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive REST Controller exposing CRUD operations for saved PolyglotMesh scripts.
 * Supports both canonical (/api/scripts) and versioned (/api/v1/scripts) API paths.
 */
@RestController
@RequestMapping({"/api/scripts", "/api/v1/scripts"})
public class ScriptController {

    private static final Logger log = LoggerFactory.getLogger(ScriptController.class);

    private final ScriptService scriptService;

    public ScriptController(ScriptService scriptService) {
        this.scriptService = scriptService;
    }

    @PostMapping
    public Mono<ResponseEntity<ScriptDocument>> createScript(@Valid @RequestBody ScriptRequestDto request) {
        log.debug("Received create script request: '{}'", request.getName());
        return scriptService.createScript(request)
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved));
    }

    @GetMapping
    public Flux<ScriptDocument> getAllScripts() {
        log.debug("Received list all scripts request");
        return scriptService.getAllScripts();
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<ScriptDocument>> getScriptById(@PathVariable("id") String id) {
        log.debug("Received get script by id request: '{}'", id);
        return scriptService.getScriptById(id)
                .map(ResponseEntity::ok);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<ScriptDocument>> updateScript(
            @PathVariable("id") String id,
            @Valid @RequestBody ScriptRequestDto request) {
        log.debug("Received update script request for id: '{}'", id);
        return scriptService.updateScript(id, request)
                .map(ResponseEntity::ok);
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> deleteScript(@PathVariable("id") String id) {
        log.debug("Received delete script request for id: '{}'", id);
        return scriptService.deleteScript(id)
                .thenReturn(ResponseEntity.noContent().build());
    }
}
