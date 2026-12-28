package com.heritage.platform.service;

import com.heritage.platform.security.CurrentUser;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrudService {
  private final JdbcTemplate jdbcTemplate;
  private final PasswordEncoder passwordEncoder;
  private final WorkService workService;
  private final Map<String, ResourceConfig> resources;

  public CrudService(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder, WorkService workService) {
    this.jdbcTemplate = jdbcTemplate;
    this.passwordEncoder = passwordEncoder;
    this.workService = workService;
    this.resources = Map.of(
        "users", new ResourceConfig("users", "user_id",
            Set.of("username", "password", "phone", "email", "role", "avatar", "bio", "enabled")),
        "works", new ResourceConfig("works", "work_id",
            Set.of("user_id", "title", "category", "image_path", "description", "is_public", "keywords")),
        "taxonomy", new ResourceConfig("taxonomy", "tax_id",
            Set.of("parent_id", "name", "category", "level", "cultural_meaning", "description")),
        "recognition-tasks", new ResourceConfig("recognition_tasks", "task_id",
            Set.of("user_id", "image_path", "specified_category", "results_json", "user_feedback", "feedback_text", "user_ip")),
        "comments", new ResourceConfig("work_comments", "comment_id",
            Set.of("work_id", "user_id", "parent_id", "content", "status")),
        "favorites", new ResourceConfig("work_favorites", "favorite_id", Set.of("user_id", "work_id")),
        "likes", new ResourceConfig("work_likes", "like_id", Set.of("user_id", "work_id"))
    );
  }

  public List<Map<String, Object>> list(String resource) {
    ResourceConfig config = configFor(resource);
    List<Object> parameters = new ArrayList<>();
    String scope = readScope(resource, parameters);
    return jdbcTemplate.queryForList(
        "SELECT " + readColumns(resource) + " FROM " + config.tableName() + " WHERE " + scope
            + " ORDER BY " + config.idColumn() + " DESC LIMIT 100", parameters.toArray());
  }

  public Map<String, Object> get(String resource, Long id) {
    ResourceConfig config = configFor(resource);
    List<Object> parameters = new ArrayList<>(List.of(id));
    String scope = readScope(resource, parameters);
    return jdbcTemplate.queryForMap(
        "SELECT " + readColumns(resource) + " FROM " + config.tableName() + " WHERE "
            + config.idColumn() + " = ? AND " + scope, parameters.toArray());
  }

  @Transactional("mysqlTransactionManager")
  public Map<String, Object> create(String resource, Map<String, Object> payload) {
    ResourceConfig config = configFor(resource);
    Map<String, Object> values = allowedValues(config, payload);
    if (config.writableColumns().contains("user_id")) {
      values.put("user_id", requireOwnerId(values));
    }
    if ("works".equals(resource)) {
      checkWorkFields(values);
    }
    if (config.writableColumns().contains("work_id")) {
      Long workId = parseId(values.get("work_id"));
      workService.lockVisibleWork(workId);
      if ("comments".equals(resource) && values.get("parent_id") != null) {
        jdbcTemplate.queryForObject("SELECT comment_id FROM work_comments WHERE comment_id = ? AND work_id = ?",
            Long.class, parseId(values.get("parent_id")), workId);
      }
    }
    if ("users".equals(resource)) {
      CurrentUser.requireAdmin();
      Object password = values.get("password");
      if (!(password instanceof String rawPassword) || rawPassword.isBlank()) {
        throw new IllegalArgumentException("Password is required");
      }
      values.put("password", passwordEncoder.encode(rawPassword));
    }
    if (values.isEmpty()) {
      throw new IllegalArgumentException("No writable fields supplied for " + resource);
    }

    List<String> columns = new ArrayList<>(values.keySet());
    String placeholders = String.join(", ", columns.stream().map(column -> "?").toList());
    String sql = "INSERT INTO " + config.tableName()
        + " (" + String.join(", ", columns) + ") VALUES (" + placeholders + ")";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
      int index = 1;
      for (String column : columns) {
        ps.setObject(index++, values.get(column));
      }
      return ps;
    }, keyHolder);

    return Map.of(config.idColumn(), keyHolder.getKey().longValue());
  }

  @Transactional("mysqlTransactionManager")
  public Map<String, Object> update(String resource, Long id, Map<String, Object> payload) {
    ResourceConfig config = configFor(resource);
    Map<String, Object> values = allowedValues(config, payload);
    if (values.containsKey("user_id")) {
      requireOwnerId(values);
      values.remove("user_id");
    }
    values.remove("work_id");
    if ("comments".equals(resource)) {
      values.remove("parent_id");
    }
    if ("users".equals(resource)) {
      values.keySet().removeAll(Set.of("password", "role", "enabled"));
    }
    if ("works".equals(resource)) {
      checkWorkFields(values);
    }
    if (values.isEmpty()) {
      throw new IllegalArgumentException("No writable fields supplied for " + resource);
    }

    String assignments = String.join(", ", values.keySet().stream().map(column -> column + " = ?").toList());
    List<Object> keys = new ArrayList<>(List.of(id));
    String scope = writeScope(resource, keys);
    String where = " WHERE " + config.idColumn() + " = ? AND " + scope;
    List<Object> parameters = new ArrayList<>(values.values());
    parameters.addAll(keys);
    int affected = jdbcTemplate.update(
        "UPDATE " + config.tableName() + " SET " + assignments + where, parameters.toArray());
    if (affected == 0) {
      jdbcTemplate.queryForObject("SELECT " + config.idColumn() + " FROM " + config.tableName() + where,
          Long.class, keys.toArray());
    }
    return Map.of("updated", affected);
  }

  public Map<String, Object> delete(String resource, Long id) {
    ResourceConfig config = configFor(resource);
    List<Object> parameters = new ArrayList<>(List.of(id));
    String scope = writeScope(resource, parameters);
    int affected = jdbcTemplate.update(
        "DELETE FROM " + config.tableName() + " WHERE " + config.idColumn() + " = ? AND " + scope,
        parameters.toArray());
    if (affected == 0) {
      throw new EmptyResultDataAccessException(1);
    }
    return Map.of("deleted", affected);
  }

  private String readColumns(String resource) {
    return "users".equals(resource)
        ? "user_id, username, phone, email, role, avatar, bio, enabled, created_at, updated_at" : "*";
  }

  private void checkWorkFields(Map<String, Object> values) {
    if (values.containsKey("image_path")) {
      if (!(values.get("image_path") instanceof String path) || path.isBlank()) {
        throw new IllegalArgumentException("image_path must be a non-empty URL path");
      }
      workService.checkImageReference(path);
    }
  }

  private String readScope(String resource, List<Object> parameters) {
    return switch (resource) {
      case "works" -> {
        parameters.add(CurrentUser.requireId());
        yield "(is_public = TRUE OR user_id = ?)";
      }
      case "recognition-tasks" -> {
        parameters.add(CurrentUser.requireId());
        yield "user_id = ?";
      }
      case "comments" -> visibleWorkScope(resource, parameters);
      case "favorites", "likes" -> writeScope(resource, parameters);
      default -> "1 = 1";
    };
  }

  private String writeScope(String resource, List<Object> parameters) {
    if ("taxonomy".equals(resource)) {
      return "1 = 1";
    }
    parameters.add(CurrentUser.requireId());
    if (Set.of("comments", "favorites", "likes").contains(resource)) {
      return "user_id = ? AND " + visibleWorkScope(resource, parameters);
    }
    return "user_id = ?";
  }

  private String visibleWorkScope(String resource, List<Object> parameters) {
    parameters.add(CurrentUser.requireId());
    return "EXISTS (SELECT 1 FROM works w WHERE w.work_id = " + configFor(resource).tableName()
        + ".work_id AND (w.is_public = TRUE OR w.user_id = ?))";
  }

  private Long requireOwnerId(Map<String, Object> values) {
    Object userId = values.get("user_id");
    return CurrentUser.requireId(userId == null ? null : parseId(userId));
  }

  private Long parseId(Object value) {
    try {
      return Long.valueOf(String.valueOf(value));
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException("IDs must be whole numbers", ex);
    }
  }

  private ResourceConfig configFor(String resource) {
    ResourceConfig config = resources.get(resource);
    if (config == null) {
      throw new IllegalArgumentException("Unsupported resource: " + resource);
    }
    return config;
  }

  private Map<String, Object> allowedValues(ResourceConfig config, Map<String, Object> payload) {
    Map<String, Object> values = new LinkedHashMap<>();
    payload.forEach((key, value) -> {
      if (config.writableColumns().contains(key)) {
        values.put(key, value);
      }
    });
    if ("works".equals(config.tableName()) && values.containsKey("keywords")) {
      if (!(values.get("keywords") instanceof List<?> words) || words.size() > 8
          || words.stream().anyMatch(word -> !(word instanceof String s) || s.isBlank() || s.length() > 12)) {
        throw new IllegalArgumentException("Invalid work keywords");
      }
      try {
        values.put("keywords", new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(words));
      } catch (com.fasterxml.jackson.core.JsonProcessingException error) {
        throw new IllegalArgumentException("Invalid work keywords", error);
      }
    }
    return values;
  }

  private record ResourceConfig(String tableName, String idColumn, Set<String> writableColumns) {}
}
