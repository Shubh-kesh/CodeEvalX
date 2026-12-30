package com.codeevalx.common.error;

/** The requested resource does not exist, or the caller may not know that it exists. */
public class NotFoundException extends ApiException {

  public NotFoundException(String message) {
    super(ErrorCode.NOT_FOUND, message);
  }
}
