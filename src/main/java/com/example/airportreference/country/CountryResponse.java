package com.example.airportreference.country;

/**
 * API representation of a Country.
 *
 * @param id database identifier
 * @param countryCode unique Country code
 * @param countryName Country display name
 */
public record CountryResponse(Long id, String countryCode, String countryName) {
    /**
     * Maps a Country entity to its API representation.
     *
     * @param country entity returned by persistence
     * @return response values for the Country
     */
    public static CountryResponse from(Country country) {
        return new CountryResponse(country.getId(), country.getCountryCode(), country.getCountryName());
    }
}
