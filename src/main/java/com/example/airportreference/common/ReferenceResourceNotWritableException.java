package com.example.airportreference.common;

/**
 * Signals an attempted write to a reference resource that is configured read-only.
 */
public class ReferenceResourceNotWritableException extends RuntimeException {
    /**
     * Creates a read-only-resource error.
     *
     * @param resourceName URL slug of the resource that rejected the write
     */
    public ReferenceResourceNotWritableException(String resourceName) {
        super("Reference resource is read-only: " + resourceName);
    }
}
