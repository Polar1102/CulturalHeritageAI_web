package com.heritage.platform.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
  private CurrentUser() {}

  public static Long idOrNull() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null && authentication.getPrincipal() instanceof Long id ? id : null;
  }

  public static Long requireId() {
    Long id = idOrNull();
    if (id == null) {
      throw new AccessDeniedException("Login required");
    }
    return id;
  }

  public static Long requireId(Long suppliedId) {
    Long id = requireId();
    if (suppliedId != null && !id.equals(suppliedId)) {
      throw new AccessDeniedException("The user ID must match the signed-in account");
    }
    return id;
  }

  public static void requireAdmin() {
    requireId();
    boolean admin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
        .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    if (!admin) {
      throw new AccessDeniedException("Administrator access required");
    }
  }
}
