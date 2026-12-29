package com.example.airportreference.common;

import java.util.Map;

/**
 * Signals invalid request fields or query parameters and carries field-level
 * messages for {@link GlobalExceptionHandler} to return as a 400 response.
 */
public class RequestValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    /**
     * Creates a validation failure with the affected fields and messages.
     *
     * @param fieldErrors map from request field/filter names to validation messages
     */
    public RequestValidationException(Map<String, String> fieldErrors) {
        super("Request validation failed");
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    /**
     * Returns the validation messages associated with the invalid request fields.
     *
     * @return immutable field-to-message map
     */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
