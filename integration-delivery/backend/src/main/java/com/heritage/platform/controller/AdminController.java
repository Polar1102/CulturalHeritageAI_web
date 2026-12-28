package com.heritage.platform.controller;

import com.heritage.platform.security.CurrentUser;
import com.heritage.platform.service.WorkService;
import com.heritage.platform.service.DataSyncService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

  private final JdbcTemplate jdbcTemplate;
  private final WorkService workService;
  private final DataSyncService dataSyncService;
  private final ObjectMapper objectMapper;

  public AdminController(JdbcTemplate jdbcTemplate, WorkService workService,
                         DataSyncService dataSyncService, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.workService = workService;
    this.dataSyncService = dataSyncService;
    this.objectMapper = objectMapper;
  }

  // ============================================================
  // 模型重训练队列导出
  // GET /api/admin/retraining-queue?status=pending
  // ============================================================
  @GetMapping("/retraining-queue")
  public List<Map<String, Object>> listRetrainingQueue(
      @RequestParam(defaultValue = "pending") String status) {
    return jdbcTemplate.queryForList("""
        SELECT
          mrq.queue_id,
          mrq.task_id,
          mrq.user_id,
          u.username,
          mrq.image_path,
          rt.results_json,
          rt.user_feedback,
          rt.feedback_text,
          mrq.status,
          mrq.created_at
        FROM model_retraining_queue mrq
        JOIN recognition_tasks rt ON rt.task_id = mrq.task_id
        JOIN users u ON u.user_id = mrq.user_id
        WHERE mrq.status = ?
        ORDER BY mrq.created_at DESC
        LIMIT 200
        """, status);
  }

  // ============================================================
  // 标记重训练队列状态
  // PUT /api/admin/retraining-queue/{queueId}?status=exported
  // ============================================================
  @PutMapping("/retraining-queue/{queueId}")
  public Map<String, Object> updateQueueStatus(
      @PathVariable Long queueId,
      @RequestParam String status) {
    int updated = jdbcTemplate.update(
        "UPDATE model_retraining_queue SET status = ?, exported_at = NOW() WHERE queue_id = ?",
        status, queueId);
    return Map.of("updated", updated);
  }

  // ============================================================
  // 知识条目审核列表
  // GET /api/admin/knowledge-reviews?status=pending
  // ============================================================
  @GetMapping("/knowledge-reviews")
  public List<Map<String, Object>> listReviews(
      @RequestParam(defaultValue = "pending") String status) {
    return jdbcTemplate.queryForList("""
        SELECT
          kr.review_id,
          kr.submitter_id,
          u1.username AS submitter_name,
          kr.reviewer_id,
          u2.username AS reviewer_name,
          kr.entity_type,
          kr.entity_id,
          kr.proposed_content,
          kr.status,
          kr.review_comment,
          kr.submitted_at,
          kr.reviewed_at
        FROM knowledge_reviews kr
        JOIN users u1 ON u1.user_id = kr.submitter_id
        LEFT JOIN users u2 ON u2.user_id = kr.reviewer_id
        WHERE kr.status = ?
        ORDER BY kr.submitted_at ASC
        """, status);
  }

  // ============================================================
  // 审核知识条目（通过/驳回）
  // PUT /api/admin/knowledge-reviews/{reviewId}
  // ============================================================
  @PutMapping("/knowledge-reviews/{reviewId}")
  @Transactional("mysqlTransactionManager")
  public Map<String, Object> reviewEntry(
      @PathVariable Long reviewId,
      @RequestBody Map<String, Object> body) {
    CurrentUser.requireAdmin();
    Long reviewer = CurrentUser.requireId();
    String status = (String) body.getOrDefault("status", "approved");
    String comment = (String) body.getOrDefault("comment", "");
    if (!List.of("approved", "rejected").contains(status)) {
      throw new IllegalArgumentException("Invalid review status");
    }
    var rows = jdbcTemplate.queryForList("""
        SELECT entity_type, entity_id, proposed_content FROM knowledge_reviews
        WHERE review_id = ? AND status = 'pending' FOR UPDATE
        """, reviewId);
    if (rows.isEmpty()) return Map.of("updated", 0);
    var review = rows.get(0);
    if ("approved".equals(status)) {
      long workId = workId(review.get("entity_type"), review.get("entity_id"));
      int written = jdbcTemplate.update("UPDATE works SET description = ? WHERE work_id = ?",
          proposedDescription(review.get("proposed_content")), workId);
      if (written == 0) throw new org.springframework.dao.EmptyResultDataAccessException(1);
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          try {
            dataSyncService.refreshWorks();
          } catch (RuntimeException error) {
            org.slf4j.LoggerFactory.getLogger(AdminController.class)
                .warn("Review committed; search index sync failed for work {}", workId, error);
          }
        }
      });
    }

    int updated = jdbcTemplate.update("""
        UPDATE knowledge_reviews
        SET status = ?, review_comment = ?, reviewer_id = ?, reviewed_at = NOW()
        WHERE review_id = ?
        """, status, comment, reviewer, reviewId);
    return Map.of("updated", updated);
  }

  // ============================================================
  // 用户收藏列表
  // GET /api/admin/users/{userId}/favorites
  // ============================================================
  @GetMapping("/users/{userId}/favorites")
  public List<Map<String, Object>> userFavorites(@PathVariable Long userId) {
    return workService.favoritesForUser(userId, CurrentUser.requireId());
  }

  // ============================================================
  // 提交知识条目审核
  // POST /api/admin/knowledge-reviews
  // ============================================================
  @PostMapping("/knowledge-reviews")
  @Transactional("mysqlTransactionManager")
  public Map<String, Object> submitReview(
      @RequestBody Map<String, Object> body) {
    Long submitter = CurrentUser.requireId();
    long id = workId(body.get("entityType"), body.get("entityId"));
    proposedDescription(body.get("proposedContent"));
    workService.lockVisibleWork(id);
    jdbcTemplate.update("""
        INSERT INTO knowledge_reviews (submitter_id, entity_type, entity_id, proposed_content)
        VALUES (?, ?, ?, ?)
        """,
        submitter,
        "work",
        id,
        body.get("proposedContent"));
    return Map.of("submitted", true);
  }

  private long workId(Object type, Object id) {
    if (!"work".equals(type) || !(id instanceof Number number) || number.longValue() <= 0) {
      throw new IllegalArgumentException("A valid work entity is required");
    }
    return number.longValue();
  }

  private String proposedDescription(Object input) {
    if (!(input instanceof String json)) throw new IllegalArgumentException("Expected a JSON proposal");
    try {
      var proposal = objectMapper.readTree(json);
      if (proposal == null || !proposal.isObject()) throw new IllegalArgumentException("Expected a JSON object");
      var description = proposal.path("description");
      if (!proposal.isObject() || proposal.size() != 1 || !description.isTextual()
          || description.asText().isBlank() || description.asText().length() > 1000) {
        throw new IllegalArgumentException("Only a nonempty work description up to 1000 characters is supported");
      }
      return description.asText().strip();
    } catch (JsonProcessingException error) {
      throw new IllegalArgumentException("Invalid proposal JSON", error);
    }
  }
}
