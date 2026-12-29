package com.example.airportreference.common;

/**
 * Signals that a request body is null or cannot be converted to its expected DTO.
 */
public class InvalidRequestPayloadException extends RuntimeException {
    /**
     * Creates an invalid-payload error.
     *
     * @param message explanation of the malformed request body
     */
    public InvalidRequestPayloadException(String message) {
        super(message);
    }
}
