package com.example.airportreference.country;

import com.example.airportreference.common.ConflictException;
import com.example.airportreference.common.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Applies Country business rules and coordinates transactional persistence.
 */
@Service
public class CountryService {
    private static final Logger logger = LoggerFactory.getLogger(CountryService.class);

    private final CountryRepository countryRepository;

    /**
     * Creates the service with its Country persistence dependency.
     *
     * @param countryRepository repository used to load and store Countries
     */
    public CountryService(CountryRepository countryRepository) {
        this.countryRepository = countryRepository;
    }

    /**
     * Returns all Countries ordered by name.
     *
     * @return Country response records ordered alphabetically by country name
     */
    @Transactional(readOnly = true)
    public List<CountryResponse> list() {
        logger.debug("Listing countries");
        return countryRepository.findAllByOrderByCountryNameAsc()
                .stream()
                .map(CountryResponse::from)
                .toList();
    }

    /**
     * Finds one Country and converts it to the API response shape.
     *
     * @param id database identifier to find
     * @return the matching Country response
     * @throws ResourceNotFoundException if no Country has the supplied identifier
     */
    @Transactional(readOnly = true)
    public CountryResponse get(Long id) {
        logger.debug("Retrieving country: id={}", id);
        return CountryResponse.from(findCountry(id));
    }

    /**
     * Normalizes the code, checks for duplicates, and persists a new Country.
     *
     * @param request validated create fields
     * @return the persisted Country response
     * @throws ConflictException if the normalized Country code already exists
     */
    @Transactional
    public CountryResponse create(CountryRequest request) {
        logger.debug("Creating country reference record");
        String countryCode = normalizeCode(request.countryCode());
        if (countryRepository.existsByCountryCode(countryCode)) {
            logger.warn("Country create rejected because the country code conflicts with existing data");
            throw new ConflictException("Country code already exists: " + countryCode);
        }

        return save(Country.create(countryCode, request.countryName().trim()));
    }

    /**
     * Updates an existing Country after checking that its normalized code is
     * not used by another record.
     *
     * @param id identifier of the Country to update
     * @param request validated replacement fields
     * @return the updated Country response
     * @throws ResourceNotFoundException if the Country does not exist
     * @throws ConflictException if another Country already uses the requested code
     */
    @Transactional
    public CountryResponse update(Long id, CountryRequest request) {
        logger.debug("Updating country reference record: id={}", id);
        Country country = findCountry(id);
        String countryCode = normalizeCode(request.countryCode());
        if (countryRepository.existsByCountryCodeAndIdNot(countryCode, id)) {
            logger.warn("Country update rejected because the country code conflicts with existing data: id={}", id);
            throw new ConflictException("Country code already exists: " + countryCode);
        }

        country.update(countryCode, request.countryName().trim());
        return save(country);
    }

    /**
     * Deletes a Country if it exists and is not referenced by another record.
     *
     * @param id identifier of the Country to delete
     * @throws ResourceNotFoundException if the Country does not exist
     * @throws ConflictException if a foreign-key reference prevents deletion
     */
    @Transactional
    public void delete(Long id) {
        logger.debug("Deleting country reference record: id={}", id);
        Country country = findCountry(id);
        try {
            countryRepository.delete(country);
            countryRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            logger.warn("Country delete rejected by a persistence constraint: id={}", id);
            throw new ConflictException("Country is referenced by other records and cannot be deleted.");
        }
    }

    /**
     * Flushes a Country change so database constraint failures can be translated
     * into a domain conflict before returning.
     *
     * @param country Country entity to persist
     * @return the saved entity mapped to an API response
     * @throws ConflictException if a database constraint rejects the change
     */
    private CountryResponse save(Country country) {
        try {
            return CountryResponse.from(countryRepository.saveAndFlush(country));
        } catch (DataIntegrityViolationException exception) {
            logger.warn("Country persistence constraint rejected a change: id={}", country.getId());
            throw new ConflictException("Country code already exists or the record conflicts with reference data.");
        }
    }

    /**
     * Loads a Country entity by identifier.
     *
     * @param id Country database identifier
     * @return the matching entity
     * @throws ResourceNotFoundException if no Country has the supplied identifier
     */
    private Country findCountry(Long id) {
        return countryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Country", id));
    }

    /**
     * Trims a Country code and converts it to locale-independent uppercase.
     *
     * @param value code supplied by the request
     * @return normalized Country code
     */
    private String normalizeCode(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
