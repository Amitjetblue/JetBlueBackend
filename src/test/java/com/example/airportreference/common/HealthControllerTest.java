package com.example.airportreference.common;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthControllerTest {
    @Test
    void reportsApplicationAndDatabaseAsUpAfterSuccessfulDatabaseQuery() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        HealthController.HealthResponse response = new HealthController(jdbcTemplate).health();

        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.database()).isEqualTo("UP");
        verify(jdbcTemplate).queryForObject("SELECT 1", Integer.class);
    }

    @Test
    void propagatesDatabaseFailureInsteadOfReportingHealthy() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new IllegalStateException("Database unavailable"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new HealthController(jdbcTemplate).health())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
}
