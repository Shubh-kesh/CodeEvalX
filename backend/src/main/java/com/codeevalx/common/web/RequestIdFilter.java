package com.codeevalx.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every HTTP request a correlation id and writes one access-log line when it ends.
 *
 * <p>Runs once per request, before every controller. The id is:
 *
 * <ul>
 *   <li>taken from the {@code X-Request-Id} header if the client supplied a safe value,
 *   <li>otherwise generated as a UUID,
 *   <li>put into SLF4J's MDC so every log line in this request includes it,
 *   <li>sent back on the response header so the client can quote it in a bug report.
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);

  /** Only accept ids that are short and contain no control characters or spaces. */
  private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9_-]{8,64}");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    String requestId = resolveId(request.getHeader(RequestId.HEADER));
    MDC.put(RequestId.MDC_KEY, requestId);
    response.setHeader(RequestId.HEADER, requestId);

    long startedAt = System.nanoTime();
    try {
      filterChain.doFilter(request, response);
    } finally {
      long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
      log.info(
          "{} {} -> {} ({} ms)",
          request.getMethod(),
          request.getRequestURI(),
          response.getStatus(),
          durationMs);
      // Never leak the MDC entry onto the next request served by this pooled thread.
      MDC.remove(RequestId.MDC_KEY);
    }
  }

  static String resolveId(String candidate) {
    if (candidate != null && SAFE_ID.matcher(candidate).matches()) {
      return candidate;
    }
    return UUID.randomUUID().toString();
  }
}
