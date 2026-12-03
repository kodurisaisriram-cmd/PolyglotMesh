package com.polyglotmesh;

import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.service.PolyglotExecutionService;

public class Main {
    public static void main(String[] args) {
        long appStart = System.currentTimeMillis();

        System.out.println("=================================================");
        System.out.println("   PolyglotMesh - Native AOT Verification Run    ");
        System.out.println("=================================================");

        PolyglotExecutionService service = new PolyglotExecutionService();
        long initDone = System.currentTimeMillis();
        System.out.println("Engine Init Time : " + (initDone - appStart) + " ms");

        // 1. JavaScript quick test
        ExecutionResponse jsRes = service.execute(
            new ExecutionRequest("js", "console.log('JS Ready inside PolyglotMesh!');", 15000)
        );
        System.out.println("[JS]     Success=" + jsRes.isSuccess() + " | Time=" + jsRes.getExecutionTimeMs() + "ms | Output=" + jsRes.getOutput()
                + (jsRes.getError() != null ? " | Error=" + jsRes.getError() : ""));

        // 2. Python quick test (30s timeout to allow tracing agent cold-start)
        ExecutionResponse pyRes = service.execute(
            new ExecutionRequest("python", "print('Python Ready inside PolyglotMesh!')", 30000)
        );
        System.out.println("[Python] Success=" + pyRes.isSuccess() + " | Time=" + pyRes.getExecutionTimeMs() + "ms | Output=" + pyRes.getOutput()
                + (pyRes.getError() != null ? " | Error=" + pyRes.getError() : ""));

        System.out.println("Total Run Time   : " + (System.currentTimeMillis() - appStart) + " ms");
        System.out.println("=================================================");

        System.exit(0);
    }
}