package com.codeevalx.common.error;

/** One failed field validation, e.g. {@code {"field":"title","message":"must not be blank"}}. */
public record FieldViolation(String field, String message) {}
