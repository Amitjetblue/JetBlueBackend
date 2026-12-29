package com.example.airportreference.airport;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AirportRequestValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void acceptsValidRequestAndInclusiveCoordinateBoundaries() {
        AirportRequest request = request(
                "JFK",
                "John F. Kennedy International Airport",
                "US",
                true,
                new BigDecimal("-90.0"),
                new BigDecimal("180.0")
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void acceptsOptionalFieldsAndCoordinatesWhenOmitted() {
        AirportRequest request = request("JFK", "John F. Kennedy Airport", "US", false, null, null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void rejectsMissingRequiredFields() {
        AirportRequest request = new AirportRequest(
                " ",
                "",
                null,
                "",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("airportCode", "iataAirportName", "countryCode", "activeIndicator");
    }

    @Test
    void rejectsCoordinatesOutsideGeographicRanges() {
        AirportRequest request = request(
                "JFK",
                "John F. Kennedy Airport",
                "US",
                true,
                new BigDecimal("90.000001"),
                new BigDecimal("-180.000001")
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("latitude", "longitude");
    }

    @Test
    void rejectsMalformedCodesAndFieldsOverTheirMaximumLengths() {
        AirportRequest request = new AirportRequest(
                "JFK!",
                "A".repeat(161),
                "A".repeat(31),
                "U$",
                "A".repeat(21),
                "A".repeat(21),
                true,
                "A".repeat(5),
                null,
                null,
                "A".repeat(65)
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains(
                        "airportCode",
                        "iataAirportName",
                        "airportTypeCode",
                        "countryCode",
                        "stateProvinceCode",
                        "cityCode",
                        "icaoAirportCode",
                        "timezone"
                );
    }

    private AirportRequest request(
            String airportCode,
            String name,
            String countryCode,
            Boolean active,
            BigDecimal latitude,
            BigDecimal longitude
    ) {
        return new AirportRequest(
                airportCode,
                name,
                null,
                countryCode,
                null,
                null,
                active,
                null,
                latitude,
                longitude,
                null
        );
    }
}
