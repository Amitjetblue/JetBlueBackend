package com.example.airportreference.common;

/**
 * Signals that a requested reference resource or record does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    /**
     * Creates a not-found error for a named resource and identifier.
     *
     * @param resource resource type, such as Airport or Country
     * @param id missing resource name or record identifier
     */
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " not found: " + id);
    }
}
