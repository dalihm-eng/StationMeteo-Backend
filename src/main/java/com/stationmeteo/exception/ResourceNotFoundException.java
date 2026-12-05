package com.stationmeteo.exception;

/**
 * Exception levee lorsqu'une ressource demandee est introuvable.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
