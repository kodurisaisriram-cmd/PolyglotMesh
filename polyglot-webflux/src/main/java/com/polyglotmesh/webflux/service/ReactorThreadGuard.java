package com.polyglotmesh.webflux.service;

import reactor.core.scheduler.Schedulers;

/**
 * Runtime thread-isolation guard verifying that blocking GraalVM operations
 * never execute on Netty event-loop or Reactor {@code NonBlocking} threads.
 */
final class ReactorThreadGuard {

    private ReactorThreadGuard() {
    }

    static void assertOffloadedFromNonBlockingThread(String operation) {
        if (Schedulers.isInNonBlockingThread()) {
            throw new IllegalStateException(
                    "Blocking GraalVM operation '" + operation + "' must not execute on non-blocking thread: "
                            + Thread.currentThread().getName());
        }
    }
}
