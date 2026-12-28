package com.heritage.platform.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.heritage.platform.dto.CreateWorkWithTaxonomyRequest;
import com.heritage.platform.security.CurrentUser;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkService {

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public WorkService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  public Map<String, Object> addWorkWithTaxonomy(CreateWorkWithTaxonomyRequest request) {
    Long authorId = CurrentUser.requireId(request.getUserId());
    CurrentUser.requireId(request.getActorUserId());
    checkImageReference(request.getImagePath());
    String taxonomyJson = toJson(request);
    return jdbcTemplate.queryForMap(
        "CALL AddWorkWithTaxonomy(?, ?, ?, ?, ?, ?, ?, ?)",
        authorId,
        request.getTitle(),
        request.getCategory(),
        request.getImagePath(),
        request.getDescription(),
        request.getIsPublic(),
        taxonomyJson,
        authorId);
  }

  // ============================================================
  // 公开作品列表（多维度排序）
  // ============================================================
  public List<Map<String, Object>> listPublicWorks(String sortBy) {
    String safeSort = switch (sortBy) {
      case "favorites", "popular", "latest" -> sortBy;
      default -> "latest";
    };
    return jdbcTemplate.queryForList("""
        SELECT
          w.work_id,
          w.user_id,
          w.title,
          w.category,
          w.image_path,
          w.description,
          w.view_count,
          w.like_count,
          COUNT(DISTINCT wf.favorite_id) AS favorite_count,
          COUNT(DISTINCT wc.comment_id) AS comment_count,
          w.created_at
        FROM works w
        LEFT JOIN work_favorites wf ON wf.work_id = w.work_id
        LEFT JOIN work_comments wc ON wc.work_id = w.work_id AND wc.status = 'visible'
        WHERE w.is_public = TRUE
        GROUP BY w.work_id
        ORDER BY
          CASE WHEN ? = 'favorites' THEN COUNT(DISTINCT wf.favorite_id) END DESC,
          CASE WHEN ? = 'popular'   THEN w.view_count END DESC,
          CASE WHEN ? = 'latest'    THEN w.created_at END DESC,
          w.created_at DESC
        LIMIT 100
        """, safeSort, safeSort, safeSort);
  }

  public List<Map<String, Object>> listMyWorks() {
    return jdbcTemplate.queryForList("""
        SELECT work_id, user_id, title, category, image_path, description, is_public,
               view_count, like_count, created_at, updated_at
        FROM works
        WHERE user_id = ?
        ORDER BY created_at DESC, work_id DESC
        """, CurrentUser.requireId());
  }

  public Map<String, Object> publicPage(String sort, String category, String keyword, int page, int size) {
    int pageSize = Math.max(1, Math.min(size, 48));
    int pageNumber = Math.max(1, page);
    String order = switch (sort) {
      case "popular" -> "w.view_count DESC, ";
      case "favorites" -> "favorite_count DESC, ";
      default -> "";
    };
    String filter = """
        FROM works w JOIN users u ON u.user_id = w.user_id
        WHERE w.is_public = TRUE AND (? = '' OR w.category = ?)
        AND (? = '' OR LOCATE(?, CONCAT_WS(' ', w.title, u.username, w.description, w.keywords,
          CASE w.category WHEN 'porcelain' THEN '瓷器' WHEN 'embroidery' THEN '刺绣' ELSE '脸谱' END)) > 0
          OR EXISTS (SELECT 1 FROM work_taxonomy wt JOIN taxonomy t ON t.tax_id = wt.tax_id
                     WHERE wt.work_id = w.work_id AND LOCATE(?, t.name) > 0))
        """;
    String query = keyword.strip();
    Long userId = CurrentUser.idOrNull();
    var items = jdbcTemplate.queryForList("""
        SELECT w.work_id, w.user_id, w.title, w.category, w.image_path, w.description,
          w.keywords, w.created_at, w.view_count, w.like_count, u.username,
          EXISTS (SELECT 1 FROM work_likes l WHERE l.work_id = w.work_id AND l.user_id = ?) AS liked,
          EXISTS (SELECT 1 FROM work_favorites f WHERE f.work_id = w.work_id AND f.user_id = ?) AS favorited,
          (SELECT COUNT(*) FROM work_favorites f WHERE f.work_id = w.work_id) AS favorite_count
        """ + filter + " ORDER BY " + order + "w.created_at DESC, w.work_id DESC LIMIT ? OFFSET ?",
        userId, userId, category, category, query, query, query, pageSize + 1, (long) (pageNumber - 1) * pageSize);
    boolean hasNext = items.size() > pageSize;
    return Map.of("items", hasNext ? items.subList(0, pageSize) : items,
        "page", pageNumber, "size", pageSize, "hasNext", hasNext);
  }

  public List<Map<String, Object>> listMyFavorites() {
    Long userId = CurrentUser.requireId();
    return favoritesForUser(userId, userId);
  }

  public List<Map<String, Object>> favoritesForUser(Long userId, Long viewerId) {
    return jdbcTemplate.queryForList("""
        SELECT f.favorite_id, f.created_at AS favorited_at, w.work_id, w.user_id,
               w.title, w.category, w.image_path, w.is_public, w.like_count, w.view_count
        FROM work_favorites f
        JOIN works w ON w.work_id = f.work_id
        WHERE f.user_id = ? AND (w.is_public = TRUE OR w.user_id = ?)
        ORDER BY f.created_at DESC, f.favorite_id DESC
        """, userId, viewerId);
  }

  public List<Long> publicWorkIds() {
    return jdbcTemplate.queryForList("SELECT work_id FROM works WHERE is_public = TRUE", Long.class);
  }

  public void lockVisibleWork(Long workId) {
    jdbcTemplate.queryForObject("""
        SELECT work_id FROM works WHERE work_id = ? AND (is_public = TRUE OR user_id = ?) FOR UPDATE
        """, Long.class, workId, CurrentUser.requireId());
  }

  public boolean isUploadVisible(String uploadPath) {
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
        SELECT COALESCE(MAX(is_public OR (user_id <=> ?)), TRUE)
        FROM works
        WHERE RIGHT(SUBSTRING_INDEX(SUBSTRING_INDEX(image_path, '#', 1), '?', 1), CHAR_LENGTH(?)) = ?
        """, Boolean.class, CurrentUser.idOrNull(), uploadPath, uploadPath));
  }

  public void checkImageReference(String imagePath) {
    String path = URI.create(imagePath).getPath();
    if (path != null && path.startsWith("/uploads/") && !isUploadVisible(path)) {
      throw new EmptyResultDataAccessException(1);
    }
  }

  // ============================================================
  // 作品详情（含评论数、收藏数、点赞数）
  // 同时递增 view_count
  // ============================================================
  @Transactional("mysqlTransactionManager")
  public Map<String, Object> getWorkDetail(Long workId) {
    Long viewerId = CurrentUser.idOrNull();
    int updated = jdbcTemplate.update("""
        UPDATE works SET view_count = view_count + 1
        WHERE work_id = ? AND (is_public = TRUE OR user_id = ?)
        """, workId, viewerId);
    if (updated == 0) {
      throw new EmptyResultDataAccessException(1);
    }
    return jdbcTemplate.queryForMap("""
        SELECT
          w.work_id,
          w.user_id,
          w.title,
          w.category,
          w.image_path,
          w.description,
          w.is_public,
          w.keywords,
          w.view_count,
          w.like_count,
          COUNT(DISTINCT wf.favorite_id) AS favorite_count,
          COUNT(DISTINCT wc.comment_id) AS comment_count,
          w.created_at,
          w.updated_at
        FROM works w
        LEFT JOIN work_favorites wf ON wf.work_id = w.work_id
        LEFT JOIN work_comments wc ON wc.work_id = w.work_id AND wc.status = 'visible'
        WHERE w.work_id = ? AND (w.is_public = TRUE OR w.user_id = ?)
        GROUP BY w.work_id
        """, workId, viewerId);
  }

  // ============================================================
  // 切换点赞
  // ============================================================
  @Transactional("mysqlTransactionManager")
  public Map<String, Object> toggleLike(Long userId, Long workId) {
    Long actorId = CurrentUser.requireId(userId);
    lockVisibleWork(workId);
    return jdbcTemplate.queryForMap("CALL ToggleWorkLike(?, ?)", actorId, workId);
  }

  // ============================================================
  // 切换收藏
  // ============================================================
  @Transactional("mysqlTransactionManager")
  public Map<String, Object> toggleFavorite(Long userId, Long workId) {
    Long actorId = CurrentUser.requireId(userId);
    lockVisibleWork(workId);
    return jdbcTemplate.queryForMap("CALL ToggleWorkFavorite(?, ?)", actorId, workId);
  }

  // ============================================================
  // 检查用户是否已点赞
  // ============================================================
  public boolean hasLiked(Long userId, Long workId) {
    Long actorId = CurrentUser.requireId(userId);
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
        SELECT EXISTS (SELECT 1 FROM work_likes l WHERE l.work_id = w.work_id AND l.user_id = ?)
        FROM works w WHERE w.work_id = ? AND (w.is_public = TRUE OR w.user_id = ?)
        """, Boolean.class, actorId, workId, actorId));
  }

  // ============================================================
  // 检查用户是否已收藏
  // ============================================================
  public boolean hasFavorited(Long userId, Long workId) {
    Long actorId = CurrentUser.requireId(userId);
    return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
        SELECT EXISTS (SELECT 1 FROM work_favorites f WHERE f.work_id = w.work_id AND f.user_id = ?)
        FROM works w WHERE w.work_id = ? AND (w.is_public = TRUE OR w.user_id = ?)
        """, Boolean.class, actorId, workId, actorId));
  }

  private String toJson(CreateWorkWithTaxonomyRequest request) {
    try {
      return objectMapper.writeValueAsString(request.getTaxonomyIds());
    } catch (JsonProcessingException ex) {
      throw new IllegalArgumentException("Unable to serialize taxonomyIds", ex);
    }
  }
}
