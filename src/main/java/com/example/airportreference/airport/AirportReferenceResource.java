package com.example.airportreference.airport;

import com.example.airportreference.common.ValidatedRequestMapper;
import com.example.airportreference.common.reference.ReferenceDataResource;
import com.example.airportreference.common.reference.ReferenceQuery;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Adapts generic reference-data operations to Airport-specific validation,
 * filtering, and service methods.
 */
@Component
public class AirportReferenceResource implements ReferenceDataResource {
    private static final Set<String> ALLOWED_FILTERS = Set.of("search", "countryCode");

    private final AirportService airportService;
    private final ValidatedRequestMapper requestMapper;

    /**
     * Creates the Airport adapter with its business service and request mapper.
     *
     * @param airportService Airport business and persistence orchestration
     * @param requestMapper converts and validates Airport request JSON
     */
    public AirportReferenceResource(AirportService airportService, ValidatedRequestMapper requestMapper) {
        this.airportService = airportService;
        this.requestMapper = requestMapper;
    }

    /** @return the registry and URL slug for Airport operations */
    @Override
    public String resourceName() {
        return "airports";
    }

    /** @return {@code true} because Airport supports create, update, and delete */
    @Override
    public boolean writable() {
        return true;
    }

    /**
     * Validates Airport filter names, then delegates search and paging to the service.
     *
     * @param query paging values and requested filters
     * @return a paged Airport response
     */
    @Override
    public Object list(ReferenceQuery query) {
        query.rejectUnsupportedFilters(ALLOWED_FILTERS);
        return airportService.list(
                query.filter("search"),
                query.filter("countryCode"),
                query.page(),
                query.size()
        );
    }

    /**
     * Loads an Airport by identifier.
     *
     * @param id Airport database identifier
     * @return Airport response data
     */
    @Override
    public Object get(long id) {
        return airportService.get(id);
    }

    /**
     * Converts and validates the JSON body before creating an Airport.
     *
     * @param body Airport create request JSON
     * @return the created Airport response
     */
    @Override
    public Object create(JsonNode body) {
        return airportService.create(requestMapper.read(body, AirportRequest.class));
    }

    /**
     * Converts and validates the JSON body before updating an Airport.
     *
     * @param id Airport database identifier
     * @param body Airport update request JSON
     * @return the updated Airport response
     */
    @Override
    public Object update(long id, JsonNode body) {
        return airportService.update(id, requestMapper.read(body, AirportRequest.class));
    }

    /**
     * Delegates Airport removal to the business service.
     *
     * @param id Airport database identifier
     */
    @Override
    public void delete(long id) {
        airportService.delete(id);
    }
}
