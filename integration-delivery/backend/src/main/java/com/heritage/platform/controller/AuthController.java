package com.heritage.platform.controller;

import com.heritage.platform.dto.LoginRequest;
import com.heritage.platform.dto.LoginResponse;
import com.heritage.platform.dto.RegisterRequest;
import com.heritage.platform.security.JwtUtil;
import java.util.Map;
import javax.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private static final Logger log = LoggerFactory.getLogger(AuthController.class);

  private final JdbcTemplate jdbcTemplate;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtil jwtUtil;

  public AuthController(JdbcTemplate jdbcTemplate,
                        PasswordEncoder passwordEncoder,
                        JwtUtil jwtUtil) {
    this.jdbcTemplate = jdbcTemplate;
    this.passwordEncoder = passwordEncoder;
    this.jwtUtil = jwtUtil;
  }

  /**
   * 注册
   */
  @PostMapping("/register")
  public ResponseEntity<Map<String, Object>> register(
      @Valid @RequestBody RegisterRequest request) {

    // 检查用户名是否已存在
    Integer count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM users WHERE username = ?",
        Integer.class, request.getUsername());
    if (count != null && count > 0) {
      throw new DuplicateKeyException("Username already exists: " + request.getUsername());
    }

    jdbcTemplate.update(
        "INSERT INTO users (username, password, phone, email, role) VALUES (?, ?, ?, ?, ?)",
        request.getUsername(),
        passwordEncoder.encode(request.getPassword()),
        request.getPhone(),
        request.getEmail(),
        "visitor");

    Map<String, Object> user = jdbcTemplate.queryForMap(
        "SELECT user_id, username, role FROM users WHERE username = ?",
        request.getUsername());

    String token = jwtUtil.generateToken(
        (Long) user.get("user_id"),
        (String) user.get("username"),
        (String) user.get("role"));

    logAuthSuccess("REGISTER_SUCCESS", user);
    return ResponseEntity.ok(Map.of(
        "token", token,
        "userId", user.get("user_id"),
        "username", user.get("username"),
        "role", user.get("role")));
  }

  /**
   * 登录
   */
  @PostMapping("/login")
  public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
    Map<String, Object> user;
    try {
      user = jdbcTemplate.queryForMap(
          "SELECT user_id, username, password, role, enabled FROM users WHERE username = ?",
          request.getUsername());
    } catch (Exception e) {
      return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
    }

    Boolean enabled = (Boolean) user.get("enabled");
    if (enabled == null || !enabled) {
      return ResponseEntity.status(403).body(Map.of("error", "Account is disabled"));
    }

    if (!passwordEncoder.matches(request.getPassword(), (String) user.get("password"))) {
      return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
    }

    String token = jwtUtil.generateToken(
        (Long) user.get("user_id"),
        (String) user.get("username"),
        (String) user.get("role"));

    logAuthSuccess("LOGIN_SUCCESS", user);
    return ResponseEntity.ok(new LoginResponse(
        token,
        (Long) user.get("user_id"),
        (String) user.get("username"),
        (String) user.get("role")));
  }

  private void logAuthSuccess(String event, Map<String, Object> user) {
    String username = ((String) user.get("username")).replaceAll("[\\p{Cc}\\p{Zl}\\p{Zp}]", "?");
    log.info("[AUTH] {} userId={} role={} username={}", event,
        user.get("user_id"), user.get("role"), username);
  }
}
