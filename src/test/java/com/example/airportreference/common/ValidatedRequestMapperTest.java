package com.example.airportreference.common;

import com.example.airportreference.country.CountryRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidatedRequestMapperTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private final ValidatedRequestMapper mapper =
            new ValidatedRequestMapper(OBJECT_MAPPER, VALIDATOR);

    @Test
    void rejectsNullAndJsonNullBodies() {
        assertThatThrownBy(() -> mapper.read(null, CountryRequest.class))
                .isInstanceOf(InvalidRequestPayloadException.class)
                .hasMessage("Request body must not be null.");
        assertThatThrownBy(() -> mapper.read(
                OBJECT_MAPPER.getNodeFactory().nullNode(),
                CountryRequest.class
        ))
                .isInstanceOf(InvalidRequestPayloadException.class)
                .hasMessage("Request body must not be null.");
    }

    @Test
    void rejectsBodiesThatCannotBeConvertedToTheRequestType() {
        assertThatThrownBy(() -> mapper.read(
                OBJECT_MAPPER.createArrayNode().add("not an object"),
                CountryRequest.class
        ))
                .isInstanceOf(InvalidRequestPayloadException.class)
                .hasMessage("Request body does not match the expected format.");
    }

    @Test
    void reportsBeanValidationFailuresByField() {
        assertThatThrownBy(() -> mapper.read(
                OBJECT_MAPPER.createObjectNode()
                        .put("countryCode", " ")
                        .put("countryName", ""),
                CountryRequest.class
        ))
                .isInstanceOfSatisfying(RequestValidationException.class, exception ->
                        assertThat(exception.getFieldErrors())
                                .containsKeys("countryCode", "countryName"));
    }

    @Test
    void convertsAndReturnsValidRequestBodies() {
        CountryRequest request = mapper.read(
                OBJECT_MAPPER.createObjectNode()
                        .put("countryCode", "US")
                        .put("countryName", "United States"),
                CountryRequest.class
        );

        assertThat(request).isEqualTo(new CountryRequest("US", "United States"));
    }
}
