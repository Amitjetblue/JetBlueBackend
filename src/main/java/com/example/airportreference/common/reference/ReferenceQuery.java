package com.example.airportreference.common.reference;

import com.example.airportreference.common.RequestValidationException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Immutable query input shared by reference-resource list operations.
 *
 * @param page zero-based page index
 * @param size requested page size
 * @param filters resource-specific, single-valued filters
 */
public record ReferenceQuery(int page, int size, Map<String, String> filters) {
    /**
     * Copies the supplied filters so the query cannot be changed after creation.
     *
     * @param page zero-based page index
     * @param size requested page size
     * @param filters resource-specific filter values
     */
    public ReferenceQuery {
        filters = Map.copyOf(filters);
    }

    /**
     * Looks up one resource-specific filter value.
     *
     * @param name filter name
     * @return the filter value, or {@code null} when it was not supplied
     */
    public String filter(String name) {
        return filters.get(name);
    }

    /**
     * Ensures every supplied filter is supported by the selected resource.
     *
     * @param allowedFilters names accepted by that resource
     * @throws RequestValidationException if any filter is not in the allowlist
     */
    public void rejectUnsupportedFilters(Set<String> allowedFilters) {
        Map<String, String> errors = new LinkedHashMap<>();
        filters.keySet().stream()
                .filter(name -> !allowedFilters.contains(name))
                .forEach(name -> errors.put(name, "Filter is not supported for this resource."));
        if (!errors.isEmpty()) {
            throw new RequestValidationException(errors);
        }
    }
}
