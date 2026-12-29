package com.example.airportreference.airport;

import com.example.airportreference.country.Country;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * JPA entity for an Airport. Each Airport references one Country; the entity
 * factory and update method are used by {@link AirportService}.
 */
@Entity
@Table(name = "airport")
public class Airport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "airport_code", nullable = false, unique = true, length = 10)
    private String airportCode;

    @Column(name = "iata_airport_name", nullable = false, length = 160)
    private String iataAirportName;

    @Column(name = "airport_type_code", length = 30)
    private String airportTypeCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    @Column(name = "state_province_code", length = 20)
    private String stateProvinceCode;

    @Column(name = "city_code", length = 20)
    private String cityCode;

    @Column(name = "active_indicator", nullable = false)
    private boolean activeIndicator;

    @Column(name = "icao_airport_code", length = 4)
    private String icaoAirportCode;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "timezone", length = 64)
    private String timezone;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * JPA-only constructor; application code should use {@link #create}.
     */
    protected Airport() {
    }

    /**
     * Creates an Airport entity with the supplied domain fields.
     *
     * @param airportCode normalized unique Airport code
     * @param iataAirportName Airport display name
     * @param airportTypeCode optional Airport type
     * @param country required Country entity
     * @param stateProvinceCode optional state or province code
     * @param cityCode optional city code
     * @param activeIndicator whether the Airport is active
     * @param icaoAirportCode optional ICAO code
     * @param latitude optional latitude in degrees
     * @param longitude optional longitude in degrees
     * @param timezone optional timezone identifier
     * @return a new, unsaved Airport entity
     */
    public static Airport create(
            String airportCode,
            String iataAirportName,
            String airportTypeCode,
            Country country,
            String stateProvinceCode,
            String cityCode,
            boolean activeIndicator,
            String icaoAirportCode,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone
    ) {
        Airport airport = new Airport();
        airport.update(
                airportCode,
                iataAirportName,
                airportTypeCode,
                country,
                stateProvinceCode,
                cityCode,
                activeIndicator,
                icaoAirportCode,
                latitude,
                longitude,
                timezone
        );
        return airport;
    }

    /**
     * Replaces the mutable Airport fields. Validation and normalization are
     * performed by the service before this method is called.
     *
     * @param airportCode normalized unique Airport code
     * @param iataAirportName Airport display name
     * @param airportTypeCode optional Airport type
     * @param country required Country entity
     * @param stateProvinceCode optional state or province code
     * @param cityCode optional city code
     * @param activeIndicator whether the Airport is active
     * @param icaoAirportCode optional ICAO code
     * @param latitude optional latitude in degrees
     * @param longitude optional longitude in degrees
     * @param timezone optional timezone identifier
     */
    public void update(
            String airportCode,
            String iataAirportName,
            String airportTypeCode,
            Country country,
            String stateProvinceCode,
            String cityCode,
            boolean activeIndicator,
            String icaoAirportCode,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone
    ) {
        this.airportCode = airportCode;
        this.iataAirportName = iataAirportName;
        this.airportTypeCode = airportTypeCode;
        this.country = country;
        this.stateProvinceCode = stateProvinceCode;
        this.cityCode = cityCode;
        this.activeIndicator = activeIndicator;
        this.icaoAirportCode = icaoAirportCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezone = timezone;
    }

    /**
     * Initializes creation and update timestamps before the entity is inserted.
     */
    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * Refreshes the update timestamp before the entity is changed in persistence.
     */
    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    /** @return database identifier */
    public Long getId() {
        return id;
    }

    /** @return unique Airport code */
    public String getAirportCode() {
        return airportCode;
    }

    /** @return Airport display name */
    public String getIataAirportName() {
        return iataAirportName;
    }

    /** @return Airport type, or {@code null} when not specified */
    public String getAirportTypeCode() {
        return airportTypeCode;
    }

    /** @return associated Country entity */
    public Country getCountry() {
        return country;
    }

    /** @return state or province code, or {@code null} when not specified */
    public String getStateProvinceCode() {
        return stateProvinceCode;
    }

    /** @return city code, or {@code null} when not specified */
    public String getCityCode() {
        return cityCode;
    }

    /** @return whether the Airport is active */
    public boolean isActiveIndicator() {
        return activeIndicator;
    }

    /** @return ICAO code, or {@code null} when not specified */
    public String getIcaoAirportCode() {
        return icaoAirportCode;
    }

    /** @return latitude in degrees, or {@code null} when not specified */
    public BigDecimal getLatitude() {
        return latitude;
    }

    /** @return longitude in degrees, or {@code null} when not specified */
    public BigDecimal getLongitude() {
        return longitude;
    }

    /** @return timezone identifier, or {@code null} when not specified */
    public String getTimezone() {
        return timezone;
    }

    /** @return creation timestamp */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @return last update timestamp */
    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
