package com.codeevalx.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * The single JSON shape of every error response produced by the API.
 *
 * <p>{@code fieldErrors} is omitted when empty, so a normal 404 stays short.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
    Instant timestamp,
    int status,
    String code,
    String message,
    String path,
    String requestId,
    List<FieldViolation> fieldErrors) {

  public static ApiError of(
      ErrorCode errorCode,
      String message,
      String path,
      String requestId,
      List<FieldViolation> fieldErrors) {
    return new ApiError(
        Instant.now(),
        errorCode.status().value(),
        errorCode.name(),
        message,
        path,
        requestId,
        fieldErrors == null ? List.of() : List.copyOf(fieldErrors));
  }

  public static ApiError of(ErrorCode errorCode, String path, String requestId) {
    return of(errorCode, errorCode.defaultMessage(), path, requestId, List.of());
  }
}
