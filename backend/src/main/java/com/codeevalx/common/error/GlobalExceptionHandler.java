package com.codeevalx.common.error;

import com.codeevalx.common.web.RequestId;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * The single place where exceptions become HTTP responses.
 *
 * <p>Controllers and services just throw. This class decides status, code, message and shape, so
 * every endpoint fails in exactly the same way.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /** Any of our {@link ApiException} subclasses: the exception already knows its code. */
  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiError> handleApiException(ApiException ex, HttpServletRequest request) {
    return build(ex.errorCode(), ex.getMessage(), request, List.of());
  }

  /** {@code @Valid} failed on a request body: report every broken field. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiError> handleValidation(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    List<FieldViolation> violations =
        ex.getBindingResult().getFieldErrors().stream()
            .map(this::toViolation)
            .sorted(Comparator.comparing(FieldViolation::field))
            .toList();
    return build(
        ErrorCode.VALIDATION_FAILED,
        ErrorCode.VALIDATION_FAILED.defaultMessage(),
        request,
        violations);
  }

  /** Body is missing, not JSON, or has the wrong JSON type. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiError> handleUnreadableBody(
      HttpMessageNotReadableException ex, HttpServletRequest request) {
    return build(ErrorCode.BAD_REQUEST, "Request body is missing or malformed", request, List.of());
  }

  /** No controller matches the route, or a static resource does not exist. */
  @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
  public ResponseEntity<ApiError> handleNoRoute(Exception ex, HttpServletRequest request) {
    return build(
        ErrorCode.NOT_FOUND,
        "No endpoint " + request.getMethod() + " " + request.getRequestURI(),
        request,
        List.of());
  }

  /**
   * Anything unexpected. The real cause goes to the server log only. The client receives a generic
   * message, never a stack trace, SQL fragment or class name.
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
    log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
    return build(
        ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.defaultMessage(), request, List.of());
  }

  private ResponseEntity<ApiError> build(
      ErrorCode code, String message, HttpServletRequest request, List<FieldViolation> violations) {
    ApiError body =
        ApiError.of(code, message, request.getRequestURI(), RequestId.current(), violations);
    return ResponseEntity.status(code.status()).body(body);
  }

  private FieldViolation toViolation(FieldError error) {
    String message =
        error.getDefaultMessage() == null ? "invalid value" : error.getDefaultMessage();
    return new FieldViolation(error.getField(), message);
  }
}
