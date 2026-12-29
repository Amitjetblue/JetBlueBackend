package com.example.airportreference;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot entry point for the Airport Reference API.
 */
@SpringBootApplication
public class AirportReferenceApplication {
    /**
     * Starts the Spring application context and embedded web server.
     *
     * @param args command-line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(AirportReferenceApplication.class, args);
    }
}

