package com.heritage.platform.service;

import com.heritage.platform.security.CurrentUser;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class CommentService {

  private final JdbcTemplate jdbcTemplate;

  public CommentService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  // ============================================================
  // 作品顶层评论列表（parent_id IS NULL）
  // ============================================================
  public List<Map<String, Object>> listTopLevelComments(Long workId) {
    return jdbcTemplate.queryForList("""
        SELECT
          wc.comment_id,
          wc.work_id,
          wc.user_id,
          u.username,
          u.avatar,
          wc.parent_id,
          wc.content,
          wc.like_count,
          wc.status,
          wc.created_at,
          wc.updated_at
        FROM work_comments wc
        JOIN users u ON u.user_id = wc.user_id
        JOIN works w ON w.work_id = wc.work_id
        WHERE wc.work_id = ?
          AND (w.is_public = TRUE OR w.user_id = ?)
          AND wc.status = 'visible'
          AND wc.parent_id IS NULL
        ORDER BY wc.created_at DESC
        """, workId, CurrentUser.idOrNull());
  }

  // ============================================================
  // 子回复列表（按 parent_id 获取）
  // ============================================================
  public List<Map<String, Object>> listReplies(Long parentId) {
    return jdbcTemplate.queryForList("""
        SELECT
          wc.comment_id,
          wc.work_id,
          wc.user_id,
          u.username,
          u.avatar,
          wc.parent_id,
          wc.content,
          wc.like_count,
          wc.status,
          wc.created_at,
          wc.updated_at
        FROM work_comments wc
        JOIN users u ON u.user_id = wc.user_id
        JOIN work_comments parent ON parent.comment_id = wc.parent_id AND parent.work_id = wc.work_id
        JOIN works w ON w.work_id = wc.work_id
        WHERE wc.parent_id = ?
          AND (w.is_public = TRUE OR w.user_id = ?)
          AND parent.status = 'visible'
          AND wc.status = 'visible'
        ORDER BY wc.created_at ASC
        """, parentId, CurrentUser.idOrNull());
  }
}
