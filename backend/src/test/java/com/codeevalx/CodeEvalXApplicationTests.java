package com.codeevalx;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test: does the whole application context start?
 *
 * <p>It catches wiring mistakes (a missing bean, a bad property) that slice tests miss. It does not
 * need a running database, because no connection is opened until something asks for one.
 */
@SpringBootTest
@ActiveProfiles("test")
class CodeEvalXApplicationTests {

  @Test
  void contextLoads() {}
}
