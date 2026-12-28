package com.heritage.platform.config;

import java.util.concurrent.TimeUnit;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

final class ApiRequestLoggingInterceptor implements HandlerInterceptor {

  private static final Logger log = LoggerFactory.getLogger(ApiRequestLoggingInterceptor.class);
  private static final String START_TIME = ApiRequestLoggingInterceptor.class.getName() + ".startTime";

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    request.setAttribute(START_TIME, System.nanoTime());
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                              Object handler, Exception exception) {
    long startTime = (long) request.getAttribute(START_TIME);
    long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
    int status = response.getStatus();
    if (exception != null && !response.isCommitted() && status < 400) {
      status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
    }

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    Object principal = authentication == null ? null : authentication.getPrincipal();
    Object userId = principal instanceof Long ? principal : "-";
    log.info("[API] {} {} status={} userId={} elapsedMs={}", request.getMethod(),
        request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE), status, userId, elapsedMs);
  }
}
