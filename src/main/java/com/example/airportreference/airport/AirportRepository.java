package com.example.airportreference.airport;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data persistence operations for Airport entities.
 */
public interface AirportRepository extends JpaRepository<Airport, Long> {
    /**
     * Checks whether an Airport already uses the supplied code.
     *
     * @param airportCode normalized Airport code
     * @return {@code true} when a matching record exists
     */
    boolean existsByAirportCode(String airportCode);

    /**
     * Checks whether a different Airport uses the supplied code.
     *
     * @param airportCode normalized Airport code
     * @param id identifier to exclude from the check
     * @return {@code true} when another matching record exists
     */
    boolean existsByAirportCodeAndIdNot(String airportCode, Long id);

    /**
     * Finds a page of Airports by optional Airport-code substring and Country-code
     * equality filters.
     *
     * @param search optional Airport-code substring; null or blank disables this filter
     * @param countryCode optional exact Country code; null or blank disables this filter
     * @param pageable page number and size
     * @return matching Airport entities and page metadata
     */
    @Query("""
            select a from Airport a
            where (:search is null or :search = ''
                or lower(a.airportCode) like lower(concat('%', :search, '%')))
              and (:countryCode is null or :countryCode = ''
                or upper(a.country.countryCode) = upper(:countryCode))
            """)
    Page<Airport> search(
            @Param("search") String search,
            @Param("countryCode") String countryCode,
            Pageable pageable
    );
}
