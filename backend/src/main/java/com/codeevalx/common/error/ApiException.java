package com.codeevalx.common.error;

/**
 * Base class for business failures that should become a specific HTTP error response.
 *
 * <p>Services throw subclasses like {@link NotFoundException}; they never build HTTP responses
 * themselves. {@link GlobalExceptionHandler} translates.
 */
public abstract class ApiException extends RuntimeException {

  private final ErrorCode errorCode;

  protected ApiException(ErrorCode errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public ErrorCode errorCode() {
    return errorCode;
  }
}
