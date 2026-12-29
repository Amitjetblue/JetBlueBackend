package com.example.airportreference.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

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

    private HttpServletRequest request(String path) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(path);
        return request;
    }
}
