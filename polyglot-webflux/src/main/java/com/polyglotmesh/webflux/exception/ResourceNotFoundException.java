package com.polyglotmesh.webflux.exception;

/**
 * Thrown when a requested MongoDB entity (such as a saved script or product)
 * does not exist for the given identifier. Maps to HTTP 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
