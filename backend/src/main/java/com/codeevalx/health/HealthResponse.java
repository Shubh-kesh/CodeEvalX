package com.codeevalx.health;

/**
 * The API's answer to "are you alive, and is your database reachable?".
 *
 * A record is the modern Java way to write an immutable data carrier: the compiler
 * generates the constructor, accessors, equals/hashCode and toString. It serialises to
 * JSON as {"api":"UP","database":"UP","version":"0.0.1"}.
 *
 * This is the server half of the contract; frontend/src/api/health.ts is the client half.
 */
public record HealthResponse(String api, String database, String version) {
}
