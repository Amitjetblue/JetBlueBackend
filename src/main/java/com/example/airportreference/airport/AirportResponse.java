package com.example.airportreference.airport;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * API representation of an Airport, including its associated Country code and
 * creation/update timestamps.
 *
 * @param id database identifier
 * @param airportCode unique Airport code
 * @param iataAirportName Airport display name
 * @param airportTypeCode Airport type
 * @param countryCode associated Country code
 * @param stateProvinceCode state or province code
 * @param cityCode city code
 * @param activeIndicator whether the Airport is active
 * @param icaoAirportCode ICAO code
 * @param latitude latitude in degrees
 * @param longitude longitude in degrees
 * @param timezone timezone identifier
 * @param createdAt creation timestamp
 * @param updatedAt last update timestamp
 */
public record AirportResponse(
        Long id,
        String airportCode,
        String iataAirportName,
        String airportTypeCode,
        String countryCode,
        String stateProvinceCode,
        String cityCode,
        boolean activeIndicator,
        String icaoAirportCode,
        BigDecimal latitude,
        BigDecimal longitude,
        String timezone,
        Instant createdAt,
        Instant updatedAt
) {
    /**
     * Maps an Airport entity and its Country relationship to the API representation.
     *
     * @param airport entity returned by persistence
     * @return response values for the Airport
     */
    public static AirportResponse from(Airport airport) {
        return new AirportResponse(
                airport.getId(),
                airport.getAirportCode(),
                airport.getIataAirportName(),
                airport.getAirportTypeCode(),
                airport.getCountry().getCountryCode(),
                airport.getStateProvinceCode(),
                airport.getCityCode(),
                airport.isActiveIndicator(),
                airport.getIcaoAirportCode(),
                airport.getLatitude(),
                airport.getLongitude(),
                airport.getTimezone(),
                airport.getCreatedAt(),
                airport.getUpdatedAt()
        );
    }
}
