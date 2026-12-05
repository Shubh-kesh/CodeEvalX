package com.codeevalx.health;

/**
 * The API's answer to "are you alive?".
 *
 * A record is the modern Java way to write an immutable data carrier: the compiler
 * generates the constructor, accessors, equals/hashCode and toString. It serialises to
 * JSON as {"api":"UP","version":"0.0.1"}.
 */
public record HealthResponse(String api, String version) {
}
