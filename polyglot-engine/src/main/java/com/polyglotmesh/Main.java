package com.polyglotmesh;

import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.model.PolyglotScript;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.service.ScriptStorageService;

public class Main {
    public static void main(String[] args) {
        PolyglotExecutionService execService = new PolyglotExecutionService();
        ScriptStorageService scriptService = new ScriptStorageService(execService);

        // 1. List pre-seeded scripts
        System.out.println("[Step 1] Pre-seeded IDE Scripts:");
        for (PolyglotScript s : scriptService.listAllScripts()) {
            System.out.printf("  • [%s] %-25s (%s)%n", s.getId(), s.getName(), s.getLanguage());
        }
        System.out.println();

        // 2. Save a new custom Python script
        System.out.println("[Step 2] Saving New Script:");
        PolyglotScript saved = scriptService.saveScript(
                "Surge Discount Engine",
                "python",
                "price = 1000\nprint(f'Initial Surge Price: ${price}')"
        );
        System.out.println("  Saved ID   : " + saved.getId());
        System.out.println("  Created At : " + saved.getCreatedAt() + "\n");

        // 3. Update the saved script
        System.out.println("[Step 3] Updating Saved Script Code:");
        scriptService.updateScript(
                saved.getId(),
                "Surge Discount Engine v2",
                "python",
                "price = 1000\ndiscount = 0.85\nprint(f'Updated Surge Price: ${price * discount:.2f}')"
        );
        PolyglotScript reloaded = scriptService.getScriptById(saved.getId()).orElseThrow();
        System.out.println("  New Name   : " + reloaded.getName());
        System.out.println("  Updated At : " + reloaded.getUpdatedAt() + "\n");

        // 4. Load and Execute the saved script directly inside GraalVM
        System.out.println("[Step 4] Running Saved Script [" + reloaded.getId() + "] via GraalVM:");
        ExecutionResponse res = scriptService.runSavedScript(reloaded.getId());
        System.out.println("  Success : " + res.isSuccess());
        System.out.println("  Time    : " + res.getExecutionTimeMs() + " ms");
        System.out.println("  Output  : " + res.getOutput() + "\n");

        if (res.getError() != null) {
    System.out.println("  Error   : " + res.getError());
}

        // 5. Delete temporary script and verify count
        boolean deleted = scriptService.deleteScript(reloaded.getId());
        System.out.println("[Step 5] Deleted [" + reloaded.getId() + "]: " + deleted);
        System.out.println("  Remaining Scripts: " + scriptService.listAllScripts().size());

        System.exit(0);
    }
}