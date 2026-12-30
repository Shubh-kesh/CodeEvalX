package com.codeevalx.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for the id-sanitising rule: accept a safe client id, otherwise generate one. */
class RequestIdFilterTest {

  private static final String UUID_PATTERN =
      "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

  @Test
  void keepsASafeClientSuppliedId() {
    assertThat(RequestIdFilter.resolveId("client-req-12345")).isEqualTo("client-req-12345");
  }

  @Test
  void replacesAnIdThatIsTooShort() {
    assertThat(RequestIdFilter.resolveId("short")).matches(UUID_PATTERN);
  }

  @Test
  void replacesAnIdWithUnsafeCharacters() {
    assertThat(RequestIdFilter.resolveId("bad id with spaces")).matches(UUID_PATTERN);
    assertThat(RequestIdFilter.resolveId("bad\nid-12345678")).matches(UUID_PATTERN);
  }

  @Test
  void generatesAnIdWhenTheClientSentNone() {
    String first = RequestIdFilter.resolveId(null);
    String second = RequestIdFilter.resolveId(null);

    assertThat(first).matches(UUID_PATTERN);
    assertThat(second).matches(UUID_PATTERN).isNotEqualTo(first);
  }

  @Test
  void generatedIdsAreValidUuids() {
    assertThat(UUID.fromString(RequestIdFilter.resolveId(null))).isNotNull();
  }
}
