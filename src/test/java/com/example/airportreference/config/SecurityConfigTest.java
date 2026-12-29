package com.example.airportreference.config;

import com.example.airportreference.common.reference.ReferenceDataController;
import com.example.airportreference.common.reference.ReferenceDataResource;
import com.example.airportreference.common.reference.ReferenceResourceRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReferenceDataController.class)
@Import({SecurityConfig.class, WebConfig.class})
@TestPropertySource(properties = {
        "AUTH0_ISSUER_URI=https://example.auth0.com/",
        "AUTH0_AUDIENCE=https://airport-reference-api",
        "APP_CORS_ALLOWED_ORIGINS=http://localhost:3000"
})
class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReferenceResourceRegistry registry;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void mapsAuth0ScopeAndPermissionClaimsToAuthorities() {
        Jwt token = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("scope", "read:reference-data")
                .claim("permissions", List.of("write:reference-data"))
                .build();

        var authorities = new SecurityConfig().jwtAuthenticationConverter().convert(token).getAuthorities();

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .contains("SCOPE_read:reference-data", "SCOPE_write:reference-data");
    }

    @Test
    void rejectsRequestsWithoutBearerAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/airports"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(registry);
    }

    @Test
    void allowsUnauthenticatedPrometheusScrapes() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isNotFound());
    }

    @Test
    void requiresReadPermissionForAirportReads() throws Exception {
        mockMvc.perform(get("/api/v1/airports")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_write:reference-data"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(registry);
    }

    @Test
    void allowsAirportReadsWithReadPermission() throws Exception {
        ReferenceDataResource airportResource = mock(ReferenceDataResource.class);
        when(registry.get("airports")).thenReturn(airportResource);
        when(airportResource.list(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/airports")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_read:reference-data"))))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(airportResource).list(any());
    }

    @Test
    void requiresWritePermissionForAirportMutations() throws Exception {
        mockMvc.perform(post("/api/v1/airports")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_read:reference-data")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(registry);
    }
}
