package com.codeevalx.health;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * A "slice" test: only the web layer is started, the service is replaced by a mock. Fast, no
 * database, no port — and it proves the HTTP contract, which is what the frontend actually depends
 * on.
 */
@WebMvcTest(HealthController.class)
class HealthControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private DatabaseHealthService databaseHealthService;

  @Test
  void reportsBothComponentsUp() throws Exception {
    when(databaseHealthService.status()).thenReturn("UP");

    mockMvc
        .perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.api").value("UP"))
        .andExpect(jsonPath("$.database").value("UP"))
        .andExpect(jsonPath("$.version").value("0.2.0"));
  }

  @Test
  void stillAnswersWhenTheDatabaseIsDown() throws Exception {
    when(databaseHealthService.status()).thenReturn("DOWN");

    mockMvc
        .perform(get("/api/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.api").value("UP"))
        .andExpect(jsonPath("$.database").value("DOWN"));
  }

  @Test
  void everyResponseCarriesARequestIdHeader() throws Exception {
    when(databaseHealthService.status()).thenReturn("UP");

    mockMvc
        .perform(get("/api/health").header("X-Request-Id", "health-check-0001"))
        .andExpect(header().string("X-Request-Id", "health-check-0001"));
  }
}
