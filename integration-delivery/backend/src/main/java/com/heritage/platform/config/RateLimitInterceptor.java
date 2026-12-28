package com.heritage.platform.config;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 简易限流拦截器（单机内存版）。生产环境建议用 Redis + Lua。
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

  private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);

  private final int recognitionMaxPerMinute;
  private final int generalMaxPerMinute;
  private final Map<String, SlidingWindow> counters = new ConcurrentHashMap<>();

  public RateLimitInterceptor(
      @Value("${rate-limit.recognition.max-per-minute:20}") int recognitionMaxPerMinute,
      @Value("${rate-limit.general.max-per-minute:120}") int generalMaxPerMinute) {
    this.recognitionMaxPerMinute = recognitionMaxPerMinute;
    this.generalMaxPerMinute = generalMaxPerMinute;
  }

  @Override
  public boolean preHandle(HttpServletRequest request,
                           HttpServletResponse response,
                           Object handler) throws Exception {
    String path = request.getRequestURI();
    String ip = getClientIp(request);

    int limit = path.contains("/recognition") ? recognitionMaxPerMinute : generalMaxPerMinute;
    String key = ip + ":" + path;

    SlidingWindow window = counters.computeIfAbsent(key, k -> new SlidingWindow());
    synchronized (window) {
      long now = System.currentTimeMillis();
      if (now - window.startTime > 60_000) {
        window.startTime = now;
        window.count.set(1);
      } else if (window.count.incrementAndGet() > limit) {
        log.warn("Rate limit exceeded for {} on {}", ip, path);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.getWriter().write("{\"error\":\"Rate limit exceeded\"}");
        response.setContentType("application/json");
        return false;
      }
    }
    return true;
  }

  private String getClientIp(HttpServletRequest request) {
    String xff = request.getHeader("X-Forwarded-For");
    if (xff != null && !xff.isBlank()) {
      return xff.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }

  private static class SlidingWindow {
    long startTime = System.currentTimeMillis();
    final AtomicInteger count = new AtomicInteger(0);
  }
}
