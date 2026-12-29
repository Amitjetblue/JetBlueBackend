package com.example.airportreference.country;

import com.example.airportreference.common.ValidatedRequestMapper;
import com.example.airportreference.common.reference.ReferenceDataResource;
import com.example.airportreference.common.reference.ReferenceQuery;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Adapts generic reference-data operations to Country-specific service methods.
 * Country listing is unpaged and accepts no resource-specific filters.
 */
@Component
public class CountryReferenceResource implements ReferenceDataResource {
    private final CountryService countryService;
    private final ValidatedRequestMapper requestMapper;

    /**
     * Creates the Country adapter with its business service and request mapper.
     *
     * @param countryService Country business and persistence orchestration
     * @param requestMapper converts and validates Country request JSON
     */
    public CountryReferenceResource(CountryService countryService, ValidatedRequestMapper requestMapper) {
        this.countryService = countryService;
        this.requestMapper = requestMapper;
    }

    /** @return the registry and URL slug for Country operations */
    @Override
    public String resourceName() {
        return "countries";
    }

    /** @return {@code true} because Country supports create, update, and delete */
    @Override
    public boolean writable() {
        return true;
    }

    /**
     * Rejects all resource-specific filters and delegates the unpaged list to the service.
     *
     * @param query common paging and filter input; paging is not applied to Country results
     * @return Countries ordered by name
     */
    @Override
    public Object list(ReferenceQuery query) {
        query.rejectUnsupportedFilters(Set.of());
        return countryService.list();
    }

    /**
     * Loads a Country by identifier.
     *
     * @param id Country database identifier
     * @return Country response data
     */
    @Override
    public Object get(long id) {
        return countryService.get(id);
    }

    /**
     * Converts and validates the JSON body before creating a Country.
     *
     * @param body Country create request JSON
     * @return the created Country response
     */
    @Override
    public Object create(JsonNode body) {
        return countryService.create(requestMapper.read(body, CountryRequest.class));
    }

    /**
     * Converts and validates the JSON body before updating a Country.
     *
     * @param id Country database identifier
     * @param body Country update request JSON
     * @return the updated Country response
     */
    @Override
    public Object update(long id, JsonNode body) {
        return countryService.update(id, requestMapper.read(body, CountryRequest.class));
    }

    /**
     * Delegates Country removal to the business service.
     *
     * @param id Country database identifier
     */
    @Override
    public void delete(long id) {
        countryService.delete(id);
    }
}
