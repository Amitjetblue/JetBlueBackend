package com.example.airportreference.airport;

import com.example.airportreference.common.ConflictException;
import com.example.airportreference.common.InvalidReferenceException;
import com.example.airportreference.common.ResourceNotFoundException;
import com.example.airportreference.country.Country;
import com.example.airportreference.country.CountryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Applies Airport business rules and coordinates Airport and Country persistence.
 */
@Service
public class AirportService {
    private static final Logger logger = LoggerFactory.getLogger(AirportService.class);

    private final AirportRepository airportRepository;
    private final CountryRepository countryRepository;

    /**
     * Creates the service with repositories for Airports and their Country references.
     *
     * @param airportRepository repository used to load and store Airports
     * @param countryRepository repository used to resolve Airport Country codes
     */
    public AirportService(AirportRepository airportRepository, CountryRepository countryRepository) {
        this.airportRepository = airportRepository;
        this.countryRepository = countryRepository;
    }

    /**
     * Searches Airports using optional code and Country filters, then maps the
     * requested database page to API response records.
     *
     * @param search optional substring to match against an Airport code
     * @param countryCode optional Country code to match
     * @param page zero-based page index
     * @param size number of records requested per page
     * @return the result page and its pagination metadata
     */
    @Transactional(readOnly = true)
    public PageResponse<AirportResponse> list(String search, String countryCode, int page, int size) {
        logger.debug(
                "Listing airports: page={}, size={}, searchPresent={}, countryCodePresent={}",
                page,
                size,
                search != null && !search.isBlank(),
                countryCode != null && !countryCode.isBlank()
        );
        String normalizedSearch = normalizeOptional(search);
        String normalizedCountryCode = normalizeOptional(countryCode);
        Page<AirportResponse> result = airportRepository
                .search(normalizedSearch, normalizedCountryCode, PageRequest.of(page, size))
                .map(AirportResponse::from);
        return PageResponse.from(result);
    }

    /**
     * Finds an Airport and converts it to the API response shape.
     *
     * @param id Airport database identifier
     * @return the matching Airport response
     * @throws ResourceNotFoundException if no Airport has the supplied identifier
     */
    @Transactional(readOnly = true)
    public AirportResponse get(Long id) {
        logger.debug("Retrieving airport: id={}", id);
        return AirportResponse.from(findAirport(id));
    }

    /**
     * Normalizes the Airport code, checks uniqueness, resolves the Country, and
     * persists a new Airport.
     *
     * @param request validated Airport create fields
     * @return the persisted Airport response
     * @throws ConflictException if the normalized Airport code already exists
     * @throws InvalidReferenceException if the requested Country code does not exist
     */
    @Transactional
    public AirportResponse create(AirportRequest request) {
        logger.debug("Creating airport reference record");
        String airportCode = normalizeCode(request.airportCode());
        if (airportRepository.existsByAirportCode(airportCode)) {
            logger.warn("Airport create rejected because the airport code conflicts with existing data");
            throw new ConflictException("Airport code already exists: " + airportCode);
        }

        Airport airport = Airport.create(
                airportCode,
                request.iataAirportName().trim(),
                normalizeOptional(request.airportTypeCode()),
                findCountry(request.countryCode()),
                normalizeOptional(request.stateProvinceCode()),
                normalizeOptional(request.cityCode()),
                request.activeIndicator(),
                normalizeOptional(request.icaoAirportCode()),
                request.latitude(),
                request.longitude(),
                normalizeOptional(request.timezone())
        );
        return save(airport);
    }

    /**
     * Replaces the mutable fields of an existing Airport after checking its
     * identifier, code uniqueness, and Country reference.
     *
     * @param id Airport database identifier
     * @param request validated replacement fields
     * @return the updated Airport response
     * @throws ResourceNotFoundException if the Airport does not exist
     * @throws ConflictException if another Airport already uses the requested code
     * @throws InvalidReferenceException if the requested Country code does not exist
     */
    @Transactional
    public AirportResponse update(Long id, AirportRequest request) {
        logger.debug("Updating airport reference record: id={}", id);
        Airport airport = findAirport(id);
        String airportCode = normalizeCode(request.airportCode());
        if (airportRepository.existsByAirportCodeAndIdNot(airportCode, id)) {
            logger.warn("Airport update rejected because the airport code conflicts with existing data: id={}", id);
            throw new ConflictException("Airport code already exists: " + airportCode);
        }

        airport.update(
                airportCode,
                request.iataAirportName().trim(),
                normalizeOptional(request.airportTypeCode()),
                findCountry(request.countryCode()),
                normalizeOptional(request.stateProvinceCode()),
                normalizeOptional(request.cityCode()),
                request.activeIndicator(),
                normalizeOptional(request.icaoAirportCode()),
                request.latitude(),
                request.longitude(),
                normalizeOptional(request.timezone())
        );
        return save(airport);
    }

    /**
     * Deletes an Airport after confirming that it exists.
     *
     * @param id Airport database identifier
     * @throws ResourceNotFoundException if the Airport does not exist
     */
    @Transactional
    public void delete(Long id) {
        logger.debug("Deleting airport reference record: id={}", id);
        Airport airport = findAirport(id);
        airportRepository.delete(airport);
    }

    /**
     * Flushes an Airport change so database constraint errors can be translated
     * into a domain conflict before returning.
     *
     * @param airport Airport entity to persist
     * @return the saved entity mapped to an API response
     * @throws ConflictException if a database constraint rejects the change
     */
    private AirportResponse save(Airport airport) {
        try {
            return AirportResponse.from(airportRepository.saveAndFlush(airport));
        } catch (DataIntegrityViolationException exception) {
            logger.warn("Airport persistence constraint rejected a change: id={}", airport.getId());
            throw new ConflictException("Airport code already exists or the record conflicts with reference data.");
        }
    }

    /**
     * Loads an Airport entity by its identifier.
     *
     * @param id Airport database identifier
     * @return the matching Airport entity
     * @throws ResourceNotFoundException if no Airport has the supplied identifier
     */
    private Airport findAirport(Long id) {
        return airportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airport", id));
    }

    /**
     * Resolves a Country using a trimmed, uppercase code.
     *
     * @param countryCode Country code supplied in the Airport request
     * @return the matching Country entity
     * @throws InvalidReferenceException if no Country has the supplied code
     */
    private Country findCountry(String countryCode) {
        String normalizedCode = normalizeCode(countryCode);
        return countryRepository.findByCountryCode(normalizedCode)
                .orElseThrow(() -> new InvalidReferenceException(
                        "countryCode",
                        "Country code does not exist: " + normalizedCode
                ));
    }

    /**
     * Trims a required code and converts it to locale-independent uppercase.
     *
     * @param value code supplied by the request
     * @return normalized code
     */
    private String normalizeCode(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Trims an optional value and converts blank input to {@code null}.
     *
     * @param value optional request value
     * @return trimmed value, or {@code null} when absent or blank
     */
    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
