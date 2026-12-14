package com.polyglotmesh.service;

import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.model.PolyglotScript;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe CRUD repository and execution bridge for saved IDE scripts.
 * Pre-seeds starter templates and supports saving, loading, updating, deleting,
 * and running scripts by ID via PolyglotExecutionService.
 */
public class ScriptStorageService {

    private final Map<String, PolyglotScript> scriptStore = new ConcurrentHashMap<>();
    private final AtomicInteger idSequence = new AtomicInteger(100);
    private final PolyglotExecutionService executionService;

    public ScriptStorageService(PolyglotExecutionService executionService) {
        this.executionService = executionService;
        seedStarterScripts();
    }

    private void seedStarterScripts() {
        saveScript(
                "Dynamic Pricing Formula",
                "python",
                "base_price = 500\ndemand_factor = 1.35\nprint(f'Calculated Price: ${base_price * demand_factor:.2f}')"
        );
        saveScript(
                "Enterprise Tier Check",
                "js",
                "const price = 675;\nconsole.log(price > 500 ? 'Tier: Enterprise' : 'Tier: Standard');"
        );
    }

    public PolyglotScript saveScript(String name, String language, String code) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Script name cannot be empty");
        }
        String id = "script-" + idSequence.incrementAndGet();
        Instant now = Instant.now();
        PolyglotScript script = new PolyglotScript(id, name.trim(), language, code, now, now);
        scriptStore.put(id, script);
        return script;
    }

    public List<PolyglotScript> listAllScripts() {
        List<PolyglotScript> list = new ArrayList<>(scriptStore.values());
        list.sort(Comparator.comparing(PolyglotScript::getUpdatedAt).reversed());
        return list;
    }

    public Optional<PolyglotScript> getScriptById(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(scriptStore.get(id));
    }

    public Optional<PolyglotScript> updateScript(String id, String name, String language, String code) {
        PolyglotScript existing = scriptStore.get(id);
        if (existing == null) {
            return Optional.empty();
        }
        if (name != null && !name.isBlank()) existing.setName(name.trim());
        if (language != null && !language.isBlank()) existing.setLanguage(language);
        if (code != null) existing.setCode(code);
        existing.setUpdatedAt(Instant.now());
        return Optional.of(existing);
    }

    public boolean deleteScript(String id) {
        return id != null && scriptStore.remove(id) != null;
    }

    /**
     * Loads a saved script by ID and executes it directly inside GraalVM.
     */
    public ExecutionResponse runSavedScript(String id) {
        PolyglotScript script = scriptStore.get(id);
        if (script == null) {
            return new ExecutionResponse(false, null, null, "Script not found with id: " + id, 0);
        }
        return executionService.execute(script.getLanguage(), script.getCode(), 45000);
    }
}