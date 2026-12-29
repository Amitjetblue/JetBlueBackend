package com.example.airportreference.common;

/**
 * Signals that a request refers to a related record that does not exist.
 * The exception handler reports the problem as a field-level HTTP 400 error.
 */
public class InvalidReferenceException extends RuntimeException {
    private final String field;

    /**
     * Creates an invalid-reference error tied to a request field.
     *
     * @param field request field containing the invalid reference
     * @param message explanation of the missing or invalid reference
     */
    public InvalidReferenceException(String field, String message) {
        super(message);
        this.field = field;
    }

    /**
     * Returns the request field associated with the invalid reference.
     *
     * @return request field name
     */
    public String getField() {
        return field;
    }
}
