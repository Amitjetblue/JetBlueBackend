package com.example.airportreference.country;

import com.example.airportreference.common.GlobalExceptionHandler;
import com.example.airportreference.common.ValidatedRequestMapper;
import com.example.airportreference.common.reference.ReferenceDataController;
import com.example.airportreference.common.reference.ReferenceResourceRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CountryReferenceResourceTest {
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private final CountryService countryService = mock(CountryService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ValidatedRequestMapper requestMapper = new ValidatedRequestMapper(new ObjectMapper(), VALIDATOR);
        CountryReferenceResource countryResource = new CountryReferenceResource(countryService, requestMapper);
        ReferenceResourceRegistry registry = new ReferenceResourceRegistry(List.of(countryResource));
        mockMvc = MockMvcBuilders.standaloneSetup(new ReferenceDataController(registry))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listsCountriesAtExistingRouteWithIds() throws Exception {
        when(countryService.list()).thenReturn(List.of(new CountryResponse(1L, "US", "United States")));

        mockMvc.perform(get("/api/v1/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].countryCode").value("US"));

        verify(countryService).list();
    }

    @Test
    void createsCountryWithValidatedRequest() throws Exception {
        when(countryService.create(any(CountryRequest.class)))
                .thenReturn(new CountryResponse(1L, "US", "United States"));

        mockMvc.perform(post("/api/v1/countries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"countryCode":"US","countryName":"United States"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.countryName").value("United States"));

        verify(countryService).create(new CountryRequest("US", "United States"));
    }

    @Test
    void rejectsInvalidCountryBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/countries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"countryCode":"   ","countryName":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.countryCode").exists())
                .andExpect(jsonPath("$.fieldErrors.countryName").exists());

        verifyNoInteractions(countryService);
    }

    @Test
    void getsAndUpdatesCountryById() throws Exception {
        when(countryService.get(1L)).thenReturn(new CountryResponse(1L, "US", "United States"));
        when(countryService.update(1L, new CountryRequest("CA", "Canada")))
                .thenReturn(new CountryResponse(1L, "CA", "Canada"));

        mockMvc.perform(get("/api/v1/countries/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/v1/countries/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"countryCode":"CA","countryName":"Canada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.countryCode").value("CA"));

        verify(countryService).get(1L);
        verify(countryService).update(1L, new CountryRequest("CA", "Canada"));
    }

    @Test
    void deletesCountryWithNoContentResponse() throws Exception {
        mockMvc.perform(delete("/api/v1/countries/1"))
                .andExpect(status().isNoContent());

        verify(countryService).delete(1L);
    }
}
