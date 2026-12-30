package com.codeevalx.common.web;

import org.slf4j.MDC;

/**
 * Names for the correlation id that ties one HTTP request together across logs and error responses.
 */
public final class RequestId {

  /** Request/response header carrying the correlation id. */
  public static final String HEADER = "X-Request-Id";

  /** Key used in SLF4J's MDC, referenced by the log pattern as {@code %X{requestId}}. */
  public static final String MDC_KEY = "requestId";

  private RequestId() {}

  /** The id of the request currently being handled on this thread, or {@code null}. */
  public static String current() {
    return MDC.get(MDC_KEY);
  }
}
