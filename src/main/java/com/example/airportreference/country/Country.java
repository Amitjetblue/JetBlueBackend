package com.example.airportreference.country;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA entity for a Country record referenced by one or more Airports.
 */
@Entity
@Table(name = "country")
public class Country {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "country_code", nullable = false, unique = true, length = 3)
    private String countryCode;

    @Column(name = "country_name", nullable = false, length = 120)
    private String countryName;

    /**
     * JPA-only constructor; application code should use {@link #create}.
     */
    protected Country() {
    }

    /**
     * Creates a Country entity with the supplied code and name.
     *
     * @param countryCode normalized unique Country code
     * @param countryName Country display name
     * @return a new, unsaved Country entity
     */
    public static Country create(String countryCode, String countryName) {
        Country country = new Country();
        country.update(countryCode, countryName);
        return country;
    }

    /**
     * Replaces the Country code and name. Normalization and validation belong
     * to the service and request DTO.
     *
     * @param countryCode normalized unique Country code
     * @param countryName Country display name
     */
    public void update(String countryCode, String countryName) {
        this.countryCode = countryCode;
        this.countryName = countryName;
    }

    /** @return database identifier */
    public Long getId() {
        return id;
    }

    /** @return unique Country code */
    public String getCountryCode() {
        return countryCode;
    }

    /** @return Country display name */
    public String getCountryName() {
        return countryName;
    }
}
