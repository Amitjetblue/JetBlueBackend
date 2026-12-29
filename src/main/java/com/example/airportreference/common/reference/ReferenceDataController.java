package com.example.airportreference.common.reference;

import com.example.airportreference.common.ReferenceResourceNotWritableException;
import com.example.airportreference.common.RequestValidationException;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Exposes shared HTTP routes and delegates each request to a registered
 * {@link ReferenceDataResource}. Resource-specific rules remain in handlers
 * and services.
 */
@Validated
@RestController
@RequestMapping("/api/v1/{resource}")
public class ReferenceDataController {
    private static final Logger logger = LoggerFactory.getLogger(ReferenceDataController.class);

    private final ReferenceResourceRegistry registry;

    /**
     * Creates the controller with the registry used to resolve resource names.
     *
     * @param registry registry of supported reference-data handlers
     */
    public ReferenceDataController(ReferenceResourceRegistry registry) {
        this.registry = registry;
    }

    /**
     * Lists records for a resource, passing paging values and resource filters
     * to its handler.
     *
     * @param resource registered resource name from the URL
     * @param page zero-based page index
     * @param size requested page size, from 1 through 100
     * @param parameters all query parameters; page and size are separated from filters
     * @return the resource-specific list response
     */
    @GetMapping
    public Object list(
            @PathVariable String resource,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam MultiValueMap<String, String> parameters
    ) {
        logger.debug("Dispatching reference request: resource={}, operation=list, page={}, size={}",
                resource, page, size);
        return registry.get(resource).list(new ReferenceQuery(page, size, filters(parameters)));
    }

    /**
     * Creates a record after resolving and checking the selected handler.
     *
     * @param resource registered resource name from the URL
     * @param body request JSON passed to the resource handler for typed validation
     * @return the resource-specific created representation
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Object create(@PathVariable String resource, @RequestBody JsonNode body) {
        logger.debug("Dispatching reference request: resource={}, operation=create", resource);
        ReferenceDataResource handler = registry.get(resource);
        requireWritable(handler);
        return handler.create(body);
    }

    /**
     * Retrieves one record by its positive identifier.
     *
     * @param resource registered resource name from the URL
     * @param id positive record identifier
     * @return the resource-specific record representation
     */
    @GetMapping("/{id}")
    public Object get(@PathVariable String resource, @PathVariable @Min(1) long id) {
        logger.debug("Dispatching reference request: resource={}, operation=get, id={}", resource, id);
        return registry.get(resource).get(id);
    }

    /**
     * Replaces the mutable fields of one record through the selected handler.
     *
     * @param resource registered resource name from the URL
     * @param id positive record identifier
     * @param body request JSON passed to the resource handler for typed validation
     * @return the resource-specific updated representation
     */
    @PutMapping("/{id}")
    public Object update(
            @PathVariable String resource,
            @PathVariable @Min(1) long id,
            @RequestBody JsonNode body
    ) {
        logger.debug("Dispatching reference request: resource={}, operation=update, id={}", resource, id);
        ReferenceDataResource handler = registry.get(resource);
        requireWritable(handler);
        return handler.update(id, body);
    }

    /**
     * Deletes one record through the selected handler.
     *
     * @param resource registered resource name from the URL
     * @param id positive record identifier
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String resource, @PathVariable @Min(1) long id) {
        logger.debug("Dispatching reference request: resource={}, operation=delete, id={}", resource, id);
        ReferenceDataResource handler = registry.get(resource);
        requireWritable(handler);
        handler.delete(id);
    }

    /**
     * Separates reserved paging parameters from resource-specific filters and
     * rejects repeated filter values.
     *
     * @param parameters query parameters supplied by the request
     * @return single-valued filters for the resource handler
     * @throws RequestValidationException if a filter is repeated
     */
    private Map<String, String> filters(MultiValueMap<String, String> parameters) {
        Map<String, String> filters = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> parameter : parameters.entrySet()) {
            String name = parameter.getKey();
            if ("page".equals(name) || "size".equals(name)) {
                continue;
            }
            if (parameter.getValue().size() != 1) {
                throw new RequestValidationException(Map.of(
                        name,
                        "Query parameter must be specified once."
                ));
            }
            filters.put(name, parameter.getValue().get(0));
        }
        return filters;
    }

    /**
     * Prevents writes when a registered handler declares itself read-only.
     *
     * @param handler handler selected for the requested resource
     * @throws ReferenceResourceNotWritableException if the handler is read-only
     */
    private void requireWritable(ReferenceDataResource handler) {
        if (!handler.writable()) {
            throw new ReferenceResourceNotWritableException(handler.resourceName());
        }
    }
}
