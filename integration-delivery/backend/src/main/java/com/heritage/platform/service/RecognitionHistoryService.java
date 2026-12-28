package com.heritage.platform.service;

import com.heritage.platform.security.CurrentUser;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RecognitionHistoryService {

  private final JdbcTemplate jdbcTemplate;

  public RecognitionHistoryService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> historyForUser(Long userId) {
    Long actorId = CurrentUser.requireId(userId);
    return jdbcTemplate.queryForList("""
        SELECT
          task_id,
          user_id,
          image_path,
          specified_category,
          results_json,
          user_feedback,
          feedback_text,
          user_ip,
          created_at
        FROM recognition_tasks
        WHERE user_id = ?
        ORDER BY created_at DESC, task_id DESC
        """, actorId);
  }
}
