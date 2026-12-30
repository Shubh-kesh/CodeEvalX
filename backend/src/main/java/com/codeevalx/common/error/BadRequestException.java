package com.codeevalx.common.error;

/**
 * The request is malformed in a way that isn't a bean-validation failure, e.g. unreadable JSON or
 * an illegal argument in a query parameter.
 */
public class BadRequestException extends ApiException {

  public BadRequestException(String message) {
    super(ErrorCode.BAD_REQUEST, message);
  }
}
