package com.example.airportreference.common.reference;

import com.example.airportreference.common.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Builds an immutable allowlist of reference handlers at application startup.
 * Resource URL values are resolved only against this registry, never treated
 * as table names.
 */
@Component
public class ReferenceResourceRegistry {
    private static final Logger logger = LoggerFactory.getLogger(ReferenceResourceRegistry.class);
    private static final Pattern RESOURCE_NAME = Pattern.compile("[a-z][a-z0-9-]*");

    private final Map<String, ReferenceDataResource> resources;

    /**
     * Registers all Spring-provided resource handlers and verifies their names
     * are valid and unique.
     *
     * @param registeredResources all discovered {@link ReferenceDataResource} beans
     * @throws IllegalStateException if a name is invalid or registered more than once
     */
    public ReferenceResourceRegistry(List<ReferenceDataResource> registeredResources) {
        Map<String, ReferenceDataResource> resourcesByName = new HashMap<>();
        for (ReferenceDataResource resource : registeredResources) {
            String name = resource.resourceName();
            if (name == null || !RESOURCE_NAME.matcher(name).matches()) {
                logger.warn("Invalid reference resource name found during registry initialization");
                throw new IllegalStateException("Invalid reference resource name: " + name);
            }
            if (resourcesByName.putIfAbsent(name, resource) != null) {
                logger.warn("Duplicate reference resource registration: resource={}", name);
                throw new IllegalStateException("Duplicate reference resource name: " + name);
            }
        }
        this.resources = Map.copyOf(resourcesByName);
        logger.info("Registered {} reference resource handler(s)", this.resources.size());
    }

    /**
     * Resolves a URL resource name to its registered handler.
     *
     * @param resourceName resource slug from the request path
     * @return the handler registered for that slug
     * @throws ResourceNotFoundException if the resource is not registered
     */
    public ReferenceDataResource get(String resourceName) {
        ReferenceDataResource resource = resources.get(resourceName);
        if (resource == null) {
            throw new ResourceNotFoundException("Reference resource", resourceName);
        }
        return resource;
    }
}
