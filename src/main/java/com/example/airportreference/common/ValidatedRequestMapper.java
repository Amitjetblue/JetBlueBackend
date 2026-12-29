package com.example.airportreference.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Converts generic JSON request bodies into typed DTOs and applies Jakarta
 * Bean Validation before resource services are called.
 */
@Component
public class ValidatedRequestMapper {
    private final ObjectMapper objectMapper;
    private final Validator validator;

    /**
     * Creates the mapper with the application's JSON converter and validator.
     *
     * @param objectMapper Jackson mapper used to convert JSON trees
     * @param validator Bean Validation implementation
     */
    public ValidatedRequestMapper(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    /**
     * Converts a JSON body to the requested DTO type and validates its constraints.
     *
     * @param body request JSON supplied by the generic controller
     * @param requestType resource-specific DTO class
     * @param <T> DTO type
     * @return the converted DTO when conversion and validation succeed
     * @throws InvalidRequestPayloadException if the body is null or cannot be converted
     * @throws RequestValidationException if DTO constraints are violated
     */
    public <T> T read(JsonNode body, Class<T> requestType) {
        if (body == null || body.isNull()) {
            throw new InvalidRequestPayloadException("Request body must not be null.");
        }

        T request;
        try {
            request = objectMapper.treeToValue(body, requestType);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new InvalidRequestPayloadException("Request body does not match the expected format.");
        }

        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            Map<String, String> fieldErrors = new LinkedHashMap<>();
            for (ConstraintViolation<T> violation : violations) {
                fieldErrors.putIfAbsent(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()
                );
            }
            throw new RequestValidationException(fieldErrors);
        }
        return request;
    }
}
