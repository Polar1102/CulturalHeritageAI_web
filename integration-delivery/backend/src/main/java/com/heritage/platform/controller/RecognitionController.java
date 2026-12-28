package com.heritage.platform.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heritage.platform.service.AiModelService;
import com.heritage.platform.security.CurrentUser;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recognition")
public class RecognitionController {

  private final JdbcTemplate jdbcTemplate;
  private final AiModelService aiModelService;
  private final ObjectMapper objectMapper;

  public RecognitionController(JdbcTemplate jdbcTemplate,
                               AiModelService aiModelService,
                               ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.aiModelService = aiModelService;
    this.objectMapper = objectMapper;
  }

  /**
   * 上传图片 → 调用 AI 模型识别 → 保存识别任务 → 返回结果。
   * 参数：imageUrl（已上传的图片路径）或 category（可选指定品类）
   */
  @PostMapping("/upload")
  public Map<String, Object> recognize(
      @RequestParam String imageUrl,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) String requestId,
      HttpServletRequest request) {

    Long userId = CurrentUser.requireId();
    if (requestId != null && !requestId.matches("[A-Za-z0-9_-]{1,64}")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid requestId");
    }
    var existing = findRequest(userId, requestId, imageUrl, category);
    if (existing != null) return existing;

    // 1. 调用 AI 模型
    var prediction = aiModelService.predict(imageUrl, category);
    var storedResult = objectMapper.valueToTree(prediction);

    // 2. 序列化结果
    String resultsJson;
    try {
      resultsJson = objectMapper.writeValueAsString(storedResult);
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("Failed to serialize recognition results", e);
    }

    // 3. 写入 recognition_tasks
    KeyHolder keyHolder = new GeneratedKeyHolder();
    try {
      jdbcTemplate.update(connection -> {
      var ps = connection.prepareStatement(
          "INSERT INTO recognition_tasks (user_id, image_path, specified_category, results_json, user_ip, request_id) "
              + "VALUES (?, ?, ?, ?, ?, ?)",
          java.sql.Statement.RETURN_GENERATED_KEYS);
      ps.setLong(1, userId);
      ps.setString(2, imageUrl);
      ps.setString(3, category);
      ps.setString(4, resultsJson);
      ps.setString(5, request.getRemoteAddr());
      ps.setString(6, requestId);
      return ps;
      }, keyHolder);
    } catch (DuplicateKeyException error) {
      var replay = findRequest(userId, requestId, imageUrl, category);
      if (replay != null) return replay;
      throw error;
    }
    return response(keyHolder.getKey(), storedResult);
  }

  private Map<String, Object> findRequest(Long userId, String requestId, String imageUrl, String category) {
    if (requestId == null) return null;
    var rows = jdbcTemplate.queryForList("""
        SELECT task_id, image_path, specified_category, results_json FROM recognition_tasks
        WHERE user_id = ? AND request_id = ?
        """, userId, requestId);
    if (rows.isEmpty()) return null;
    var row = rows.get(0);
    if (!java.util.Objects.equals(imageUrl, row.get("image_path"))
        || !java.util.Objects.equals(category, row.get("specified_category"))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "requestId already used for a different image or category");
    }
    try {
      return response((Number) row.get("task_id"), objectMapper.readTree((String) row.get("results_json")));
    } catch (JsonProcessingException error) {
      throw new IllegalStateException("Invalid stored recognition results", error);
    }
  }

  private Map<String, Object> response(Number taskId, com.fasterxml.jackson.databind.JsonNode storedResult) {
    var results = storedResult.isArray() ? storedResult : storedResult.path("results");
    String category = storedResult.path("category").asText();
    String status = "未知".equals(category) ? "no_match"
        : results.isEmpty() || "AI服务不可用".equals(results.path(0).path("path").asText())
            ? "degraded" : "success";
    return Map.of(
        "taskId", taskId.longValue(),
        "status", status,
        "category", category,
        "scoreType", storedResult.path("scoreType").asText(),
        "results", results
    );
  }
}
