package com.codeevalx.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Pure unit test: no Spring at all. Mockito fakes the JdbcTemplate so we can simulate
 * both a healthy and an unreachable database in milliseconds.
 */
@ExtendWith(MockitoExtension.class)
class DatabaseHealthServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private DatabaseHealthService service;

    @Test
    void returnsUpWhenTheQuerySucceeds() {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        assertThat(service.status()).isEqualTo("UP");
    }

    @Test
    void returnsDownWhenTheConnectionFails() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class)))
                .thenThrow(new DataAccessResourceFailureException("connection refused"));

        assertThat(service.status()).isEqualTo("DOWN");
    }
}
