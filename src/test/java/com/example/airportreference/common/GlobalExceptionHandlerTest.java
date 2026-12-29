package com.example.airportreference.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.MethodParameter;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.MapBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.HashMap;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsDatabaseIntegrityFailuresToConflictResponse() {
        HttpServletRequest request = request("/api/v1/airports");

        ResponseEntity<ApiError> response = handler.handleDataConflict(
                new DataIntegrityViolationException("constraint"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("The request conflicts with existing reference data.");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/airports");
    }

    @Test
    void mapsInvalidParametersToBadRequestResponse() {
        HttpServletRequest request = request("/api/v1/airports");

        ResponseEntity<ApiError> response = handler.handleInvalidParameter(
                new ConstraintViolationException("invalid query", Set.of()),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("One or more request parameters are invalid.");
        assertThat(response.getBody().fieldErrors()).isEmpty();
    }

    @Test
    void mapsBeanValidationErrorsToBadRequestAndKeepsFirstErrorPerField() throws NoSuchMethodException {
        MapBindingResult bindingResult = new MapBindingResult(new HashMap<>(), "request");
        bindingResult.rejectValue("countryCode", "NotBlank", "must not be blank");
        bindingResult.rejectValue("countryCode", "Pattern", "has invalid format");
        MethodParameter parameter = new MethodParameter(
                getClass().getDeclaredMethod("validationTarget", String.class),
                0
        );

        ResponseEntity<ApiError> response = handler.handleValidation(
                new MethodArgumentNotValidException(parameter, bindingResult),
                request("/api/v1/countries")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().fieldErrors())
                .isEqualTo(java.util.Map.of("countryCode", "must not be blank"));
    }

    @Test
    void mapsRequestValidationErrorsToBadRequest() {
        ResponseEntity<ApiError> response = handler.handleRequestValidation(
                new RequestValidationException(java.util.Map.of("page", "must be non-negative")),
                request("/api/v1/airports")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().fieldErrors())
                .containsEntry("page", "must be non-negative");
    }

    @Test
    void mapsInvalidPayloadToBadRequest() {
        ResponseEntity<ApiError> response = handler.handleInvalidRequestPayload(
                new InvalidRequestPayloadException("Invalid body"),
                request("/api/v1/countries")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Invalid body");
        assertThat(response.getBody().fieldErrors()).isEmpty();
    }

    @Test
    void mapsUnreadableBodyToBadRequest() {
        ResponseEntity<ApiError> response =
                handler.handleUnreadableRequestBody(request("/api/v1/countries"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("Request body contains invalid JSON or an unsupported value.");
    }

    @Test
    void mapsInvalidReferenceToFieldLevelBadRequest() {
        ResponseEntity<ApiError> response = handler.handleInvalidReference(
                new InvalidReferenceException("countryCode", "Country code does not exist: XX"),
                request("/api/v1/airports")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().fieldErrors())
                .containsEntry("countryCode", "Country code does not exist: XX");
    }

    @Test
    void mapsDomainConflictToConflictResponse() {
        ResponseEntity<ApiError> response = handler.handleConflict(
                new ConflictException("Duplicate code"),
                request("/api/v1/countries")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Duplicate code");
    }

    @Test
    void mapsMissingResourceToNotFoundResponse() {
        ResponseEntity<ApiError> response = handler.handleNotFound(
                new ResourceNotFoundException("Country", 99L),
                request("/api/v1/countries/99")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Country not found: 99");
    }

    @Test
    void mapsReadOnlyResourceWriteToMethodNotAllowed() {
        ResponseEntity<ApiError> response = handler.handleReadOnlyResource(
                new ReferenceResourceNotWritableException("airports"),
                request("/api/v1/airports")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Reference resource is read-only: airports");
    }

    private void validationTarget(String value) {
    }

    private HttpServletRequest request(String path) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(path);
        return request;
    }
}
