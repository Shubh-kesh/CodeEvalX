package com.codeevalx.common.error;

import org.springframework.http.HttpStatus;

/**
 * The finite list of error codes the API may return. Each code fixes its HTTP status and a default
 * human message.
 *
 * <p>Adding a new failure mode means adding a value here first — so error codes stay consistent
 * instead of being invented per controller.
 */
public enum ErrorCode {
  BAD_REQUEST(HttpStatus.BAD_REQUEST, "Bad request"),
  VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Request validation failed"),
  NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
  CONFLICT(HttpStatus.CONFLICT, "Conflict"),
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");

  private final HttpStatus status;
  private final String defaultMessage;

  ErrorCode(HttpStatus status, String defaultMessage) {
    this.status = status;
    this.defaultMessage = defaultMessage;
  }

  public HttpStatus status() {
    return status;
  }

  public String defaultMessage() {
    return defaultMessage;
  }
}
