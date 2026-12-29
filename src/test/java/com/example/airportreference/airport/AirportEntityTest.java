package com.example.airportreference.airport;

import com.example.airportreference.country.Country;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AirportEntityTest {
    @Test
    void storesAirportFieldsAndMaintainsAuditTimestamps() {
        Country country = mock(Country.class);
        when(country.getCountryCode()).thenReturn("US");
        Airport airport = Airport.create(
                "JFK",
                "John F. Kennedy International Airport",
                "INTERNATIONAL",
                country,
                "NY",
                "NYC",
                true,
                "KJFK",
                new BigDecimal("40.6413"),
                new BigDecimal("-73.7781"),
                "America/New_York"
        );

        airport.onCreate();
        assertThat(airport.getCreatedAt()).isNotNull();
        assertThat(airport.getUpdatedAt()).isEqualTo(airport.getCreatedAt());
        assertThat(airport.getAirportCode()).isEqualTo("JFK");
        assertThat(airport.getIataAirportName()).isEqualTo("John F. Kennedy International Airport");
        assertThat(airport.getAirportTypeCode()).isEqualTo("INTERNATIONAL");
        assertThat(airport.getCountry()).isSameAs(country);
        assertThat(airport.getStateProvinceCode()).isEqualTo("NY");
        assertThat(airport.getCityCode()).isEqualTo("NYC");
        assertThat(airport.isActiveIndicator()).isTrue();
        assertThat(airport.getIcaoAirportCode()).isEqualTo("KJFK");
        assertThat(airport.getLatitude()).isEqualByComparingTo("40.6413");
        assertThat(airport.getLongitude()).isEqualByComparingTo("-73.7781");
        assertThat(airport.getTimezone()).isEqualTo("America/New_York");

        airport.update(
                "JFK",
                "Updated airport name",
                null,
                country,
                null,
                null,
                false,
                null,
                null,
                null,
                null
        );
        airport.onUpdate();

        assertThat(airport.getIataAirportName()).isEqualTo("Updated airport name");
        assertThat(airport.isActiveIndicator()).isFalse();
        assertThat(airport.getCreatedAt()).isNotNull();
        assertThat(airport.getUpdatedAt()).isAfterOrEqualTo(airport.getCreatedAt());
    }
}
