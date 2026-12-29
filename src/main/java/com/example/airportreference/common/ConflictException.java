package com.example.airportreference.common;

/**
 * Signals a reference-data conflict that should be returned as HTTP 409.
 */
public class ConflictException extends RuntimeException {
    /**
     * Creates a conflict with a message suitable for the API error response.
     *
     * @param message explanation of the conflicting operation
     */
    public ConflictException(String message) {
        super(message);
    }
}
