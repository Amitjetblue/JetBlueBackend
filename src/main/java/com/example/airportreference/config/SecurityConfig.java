package com.example.airportreference.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsUtils;

import java.util.Collection;
import java.util.LinkedHashSet;

/**
 * Configures stateless bearer-token authorization for the API, including
 * Auth0 JWT validation and method-based permissions.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    /**
     * Builds the API security chain. Health and preflight requests are public;
     * reference-data reads and writes require their respective authorities.
     *
     * @param http Spring Security builder
     * @param jwtAuthenticationConverter converter that maps JWT claims to authorities
     * @return configured stateless security filter chain
     * @throws Exception if Spring Security cannot build the chain
     */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(CorsUtils::isPreFlightRequest).permitAll()
                        .requestMatchers("/api/v1/health").permitAll()
                        .requestMatchers("/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/**")
                        .hasAuthority("SCOPE_read:reference-data")
                        .requestMatchers(HttpMethod.POST, "/api/v1/**")
                        .hasAuthority("SCOPE_write:reference-data")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/**")
                        .hasAuthority("SCOPE_write:reference-data")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/**")
                        .hasAuthority("SCOPE_write:reference-data")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(
                        jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)
                ))
                .build();
    }

    /**
     * Maps standard scope claims and Auth0 permissions to Spring Security
     * {@code SCOPE_} authorities.
     *
     * @return converter used to create authorities from a validated JWT
     */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new LinkedHashSet<>(scopeConverter.convert(jwt));
            Object permissionsClaim = jwt.getClaims().get("permissions");
            if (permissionsClaim instanceof Collection<?> permissions) {
                permissions.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(permission -> new SimpleGrantedAuthority("SCOPE_" + permission))
                        .forEach(authorities::add);
            }
            return authorities;
        });
        return converter;
    }

    /**
     * Creates a JWT decoder that validates the configured issuer, standard
     * token timestamps, and required API audience.
     *
     * @param issuerUri configured Auth0 issuer URI
     * @param audience API identifier expected in the JWT audience claim
     * @return decoder used by the resource server to validate bearer tokens
     */
    @Bean
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${app.auth0.audience}") String audience
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Required audience is missing", null)
                );
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuerUri),
                audienceValidator
        ));
        return decoder;
    }
}
