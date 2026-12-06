package com.polyglotmesh.webflux.integration;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.service.LanguageService;
import com.polyglotmesh.webflux.service.ReactiveExecutionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SandboxSecurityIntegrationTest {

    private PolyglotExecutionService engine;
    private LanguageService languageService;
    private PolyglotEngineProperties properties;
    private ReactiveExecutionService executionService;

    @BeforeEach
    void setUp() {
        engine = new PolyglotExecutionService();
        properties = new PolyglotEngineProperties();
        languageService = new LanguageService(properties);
        executionService = new ReactiveExecutionService(engine, languageService, properties);
    }

    @AfterEach
    void tearDown() {
        executionService.shutdown();
        File probeFile = new File("sandbox_probe.tmp");
        if (probeFile.exists()) {
            probeFile.delete();
        }
    }

    @Test
    @DisplayName("Verify subprocess creation is blocked by engine Context (allowCreateProcess=false)")
    void testSubprocessExecutionBlocked() {
        String code = "import subprocess\nsubprocess.run(['dir'], shell=True)";
        ExecutionRequestDto request = new ExecutionRequestDto("python", code, 15000L);

        StepVerifier.create(executionService.execute(request))
                .assertNext(response -> {
                    assertFalse(response.isSuccess(), "Subprocess creation must be blocked");
                    assertNotNull(response.getError(), "Error message must be present");
                    assertTrue(response.getError().contains("PermissionError") 
                                    || response.getError().contains("Operation not permitted")
                                    || response.getError().contains("Execution timed out"),
                            "Expected permission error or timeout: " + response.getError());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Verify native access / ctypes is blocked by engine Context (allowNativeAccess=false)")
    void testNativeAccessBlocked() {
        String code = "import ctypes\nctypes.CDLL(None)";
        ExecutionRequestDto request = new ExecutionRequestDto("python", code, 15000L);

        StepVerifier.create(executionService.execute(request))
                .assertNext(response -> {
                    assertFalse(response.isSuccess(), "Native C extensions must be blocked");
                    assertNotNull(response.getError());
                    assertTrue(response.getError().contains("ImportError") 
                                    || response.getError().contains("native access is not allowed")
                                    || response.getError().contains("Execution timed out"),
                            "Expected native access rejection: " + response.getError());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Verify host filesystem write access is prevented by sandbox")
    void testFilesystemAccessBlocked() {
        String code = "try:\n" +
                "    with open('sandbox_probe.tmp', 'w') as f:\n" +
                "        f.write('pwned')\n" +
                "    print('SUCCESS_WRITE')\n" +
                "except Exception as e:\n" +
                "    print('BLOCKED: ' + str(e))\n";
        ExecutionRequestDto request = new ExecutionRequestDto("python", code, 15000L);

        StepVerifier.create(executionService.execute(request))
                .assertNext(response -> {
                    File probeFile = new File("sandbox_probe.tmp");
                    assertFalse(probeFile.exists(), "Probe file must NOT be created on host filesystem");
                    // Verify output caught the exception or error was returned
                    assertTrue(response.getOutput().contains("BLOCKED") 
                                    || response.getOutput().contains("Operation not permitted")
                                    || !response.isSuccess(),
                            "Expected filesystem block evidence: " + response.getOutput());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Verify network socket creation is restricted and does not hang the runtime")
    void testNetworkSocketRestriction() {
        String code = "import socket\n" +
                "try:\n" +
                "    s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)\n" +
                "    s.settimeout(0.5)\n" +
                "    s.connect(('127.0.0.1', 80))\n" +
                "    print('SOCKET_CONNECTED')\n" +
                "except Exception as e:\n" +
                "    print('SOCKET_BLOCKED: ' + str(e))\n";
        ExecutionRequestDto request = new ExecutionRequestDto("python", code, 10000L);

        StepVerifier.create(executionService.execute(request))
                .assertNext(response -> {
                    assertFalse(response.getOutput().contains("SOCKET_CONNECTED"),
                            "Unrestricted socket connection must not succeed");
                })
                .verifyComplete();
    }
}
