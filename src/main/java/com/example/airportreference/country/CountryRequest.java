package com.example.airportreference.country;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated JSON fields accepted when creating or updating a Country.
 *
 * @param countryCode unique Country code of up to three alphanumeric characters
 * @param countryName nonblank Country display name of up to 120 characters
 */
public record CountryRequest(
        @NotBlank
        @Size(max = 3)
        @Pattern(regexp = "^[A-Za-z0-9]+$", message = "Country code may contain only letters and numbers.")
        String countryCode,

        @NotBlank
        @Size(max = 120)
        String countryName
) {
}
