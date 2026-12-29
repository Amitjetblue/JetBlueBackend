package com.example.airportreference.airport;

import com.example.airportreference.common.GlobalExceptionHandler;
import com.example.airportreference.common.HealthController;
import com.example.airportreference.common.InvalidReferenceException;
import com.example.airportreference.common.ValidatedRequestMapper;
import com.example.airportreference.common.reference.ReferenceDataController;
import com.example.airportreference.common.reference.ReferenceDataResource;
import com.example.airportreference.common.reference.ReferenceResourceRegistry;
import com.example.airportreference.common.ResourceNotFoundException;
import com.example.airportreference.common.ConflictException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReferenceDataControllerTest {
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private final AirportService airportService = mock(AirportService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ValidatedRequestMapper requestMapper = new ValidatedRequestMapper(new ObjectMapper(), VALIDATOR);
        AirportReferenceResource airportResource = new AirportReferenceResource(airportService, requestMapper);
        ReferenceResourceRegistry registry = new ReferenceResourceRegistry(List.of(airportResource));
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new ReferenceDataController(registry),
                        new HealthController(jdbcTemplate)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void healthRouteRemainsMoreSpecificThanTheGenericResourceRoute() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void listsAirportsWithSearchCountryAndPagingParameters() throws Exception {
        when(airportService.list("JFK", "US", 1, 10))
                .thenReturn(new PageResponse<>(List.of(response()), 11, 2, 1, 10));

        mockMvc.perform(get("/api/v1/airports")
                        .param("search", "JFK")
                        .param("countryCode", "US")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].airportCode").value("JFK"))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.page").value(1));

        verify(airportService).list("JFK", "US", 1, 10);
    }

    @Test
    void createsAirportAndReturnsCreatedStatus() throws Exception {
        when(airportService.create(any(AirportRequest.class))).thenReturn(response());

        mockMvc.perform(post("/api/v1/airports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.airportCode").value("JFK"));

        verify(airportService).create(any(AirportRequest.class));
    }

    @Test
    void rejectsInvalidRequestBodyBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/airports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"airportCode\":\" \",\"iataAirportName\":\"\",\"countryCode\":\"US\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.airportCode").exists());
    }

    @Test
    void rejectsUnsupportedFilters() throws Exception {
        mockMvc.perform(get("/api/v1/airports").param("unknownColumn", "value"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.unknownColumn").exists());
    }

    @Test
    void rejectsRepeatedFilterValues() throws Exception {
        mockMvc.perform(get("/api/v1/airports").param("countryCode", "US", "CA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.countryCode")
                        .value("Query parameter must be specified once."));
    }

    @Test
    void rejectsWritesToReadOnlyResources() throws Exception {
        ReferenceDataResource readOnlyResource = mock(ReferenceDataResource.class);
        when(readOnlyResource.resourceName()).thenReturn("countries");
        when(readOnlyResource.writable()).thenReturn(false);
        MockMvc readOnlyMockMvc = MockMvcBuilders.standaloneSetup(
                        new ReferenceDataController(new ReferenceResourceRegistry(List.of(readOnlyResource)))
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        readOnlyMockMvc.perform(post("/api/v1/countries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Reference resource is read-only: countries"));

        verify(readOnlyResource, never()).create(any());
    }

    @Test
    void getsAirportById() throws Exception {
        when(airportService.get(7L)).thenReturn(response());

        mockMvc.perform(get("/api/v1/airports/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airportCode").value("JFK"));

        verify(airportService).get(7L);
    }

    @Test
    void returnsNotFoundForUnknownAirport() throws Exception {
        when(airportService.get(404L)).thenThrow(new ResourceNotFoundException("Airport", 404L));

        mockMvc.perform(get("/api/v1/airports/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Airport not found: 404"))
                .andExpect(jsonPath("$.path").value("/api/v1/airports/404"));
    }

    @Test
    void updatesAirport() throws Exception {
        when(airportService.update(eq(7L), any(AirportRequest.class))).thenReturn(response());

        mockMvc.perform(put("/api/v1/airports/7")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.airportCode").value("JFK"));

        verify(airportService).update(eq(7L), any(AirportRequest.class));
    }

    @Test
    void mapsUnknownCountryToFieldLevelBadRequest() throws Exception {
        when(airportService.create(any(AirportRequest.class)))
                .thenThrow(new InvalidReferenceException("countryCode", "Country code does not exist: IN"));

        mockMvc.perform(post("/api/v1/airports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson().replace("\"US\"", "\"IN\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.countryCode")
                        .value("Country code does not exist: IN"));
    }

    @Test
    void mapsDuplicateAirportConflictToConflictStatus() throws Exception {
        when(airportService.create(any(AirportRequest.class)))
                .thenThrow(new ConflictException("Airport code already exists: JFK"));

        mockMvc.perform(post("/api/v1/airports")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Airport code already exists: JFK"));
    }

    @Test
    void deletesAirportAndReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/airports/7"))
                .andExpect(status().isNoContent());

        verify(airportService).delete(7L);
    }

    private AirportResponse response() {
        return new AirportResponse(
                7L, "JFK", "John F. Kennedy International Airport", "INTERNATIONAL",
                "US", "NY", "NYC", true, "KJFK",
                new BigDecimal("40.6413"), new BigDecimal("-73.7781"),
                "America/New_York", null, null
        );
    }

    private String validRequestJson() {
        return """
                {
                  "airportCode": "JFK",
                  "iataAirportName": "John F. Kennedy International Airport",
                  "airportTypeCode": "INTERNATIONAL",
                  "countryCode": "US",
                  "stateProvinceCode": "NY",
                  "cityCode": "NYC",
                  "activeIndicator": true,
                  "icaoAirportCode": "KJFK",
                  "latitude": 40.6413,
                  "longitude": -73.7781,
                  "timezone": "America/New_York"
                }
                """;
    }
}
