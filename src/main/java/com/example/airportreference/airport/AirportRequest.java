package com.example.airportreference.airport;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Validated JSON fields accepted when creating or updating an Airport.
 *
 * @param airportCode unique Airport code
 * @param iataAirportName Airport display name
 * @param airportTypeCode optional Airport type
 * @param countryCode code of an existing Country
 * @param stateProvinceCode optional state or province code
 * @param cityCode optional city code
 * @param activeIndicator whether the Airport is active
 * @param icaoAirportCode optional ICAO code
 * @param latitude optional latitude in degrees
 * @param longitude optional longitude in degrees
 * @param timezone optional timezone identifier
 */
public record AirportRequest(
        @NotBlank
        @Size(max = 10)
        @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "Airport code may contain only letters, numbers, and hyphens.")
        String airportCode,

        @NotBlank
        @Size(max = 160)
        String iataAirportName,

        @Size(max = 30)
        String airportTypeCode,

        @NotBlank
        @Size(max = 3)
        @Pattern(regexp = "^[A-Za-z0-9]+$", message = "Country code has an invalid format.")
        String countryCode,

        @Size(max = 20)
        String stateProvinceCode,

        @Size(max = 20)
        String cityCode,

        @NotNull
        Boolean activeIndicator,

        @Size(max = 4)
        String icaoAirportCode,

        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        BigDecimal longitude,

        @Size(max = 64)
        String timezone
) {
}
