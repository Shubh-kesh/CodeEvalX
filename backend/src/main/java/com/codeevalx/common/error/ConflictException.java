package com.codeevalx.common.error;

/**
 * The request is valid in shape but breaks a rule of the domain, e.g. a duplicate email or deleting
 * a problem that already has submissions.
 */
public class ConflictException extends ApiException {

  public ConflictException(String message) {
    super(ErrorCode.CONFLICT, message);
  }
}
