package com.example.airportreference.common;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error response returned by the REST exception handler.
 *
 * @param timestamp time the error response was created
 * @param status HTTP status code
 * @param error HTTP status reason phrase
 * @param message human-readable error summary
 * @param fieldErrors optional field- or filter-level validation messages
 * @param path request URI that produced the error
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        String path
) {
}
