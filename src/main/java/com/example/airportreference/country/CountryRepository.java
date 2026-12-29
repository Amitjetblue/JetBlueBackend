package com.example.airportreference.country;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data persistence operations for Country entities.
 */
public interface CountryRepository extends JpaRepository<Country, Long> {
    /**
     * Loads all Countries in ascending name order.
     *
     * @return Countries ordered by their display names
     */
    List<Country> findAllByOrderByCountryNameAsc();

    /**
     * Finds a Country by its normalized code.
     *
     * @param countryCode normalized Country code
     * @return the matching Country, or empty when no match exists
     */
    Optional<Country> findByCountryCode(String countryCode);

    /**
     * Checks whether a Country already uses the supplied code.
     *
     * @param countryCode normalized Country code
     * @return {@code true} when a matching record exists
     */
    boolean existsByCountryCode(String countryCode);

    /**
     * Checks whether a different Country uses the supplied code.
     *
     * @param countryCode normalized Country code
     * @param id identifier to exclude from the check
     * @return {@code true} when another matching record exists
     */
    boolean existsByCountryCodeAndIdNot(String countryCode, Long id);
}
