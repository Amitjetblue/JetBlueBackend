package com.example.airportreference.common.reference;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Contract implemented by each explicitly supported reference-data resource.
 * The controller uses it to dispatch HTTP operations without knowing the
 * resource's DTOs, services, or persistence model.
 */
public interface ReferenceDataResource {
    /**
     * Returns the URL slug used to register and address this resource.
     *
     * @return a lowercase resource name, such as {@code airports}
     */
    String resourceName();

    /**
     * Indicates whether create, update, and delete operations are supported.
     *
     * @return {@code true} when write operations are enabled
     */
    boolean writable();

    /**
     * Lists records matching the supplied paging and filter values.
     *
     * @param query shared paging and filter input
     * @return the resource-specific list representation
     */
    Object list(ReferenceQuery query);

    /**
     * Retrieves a record by its identifier.
     *
     * @param id record identifier
     * @return the resource-specific record representation
     */
    Object get(long id);

    /**
     * Validates and creates a record from its JSON request body.
     *
     * @param body untyped JSON body received at the generic controller boundary
     * @return the resource-specific created representation
     */
    Object create(JsonNode body);

    /**
     * Validates and updates a record from its JSON request body.
     *
     * @param id record identifier
     * @param body untyped JSON body received at the generic controller boundary
     * @return the resource-specific updated representation
     */
    Object update(long id, JsonNode body);

    /**
     * Deletes a record by its identifier.
     *
     * @param id record identifier
     */
    void delete(long id);
}
