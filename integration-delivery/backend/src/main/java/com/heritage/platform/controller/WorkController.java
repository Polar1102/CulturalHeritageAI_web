package com.heritage.platform.controller;

import com.heritage.platform.dto.CreateWorkWithTaxonomyRequest;
import com.heritage.platform.service.WorkService;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/works")
public class WorkController {

  private final WorkService workService;

  public WorkController(WorkService workService) {
    this.workService = workService;
  }

  // ============================================================
  // 公开作品列表（多维度排序）
  // GET /api/works/public?sort=latest|popular|favorites
  // ============================================================
  @GetMapping("/public")
  public List<Map<String, Object>> listPublicWorks(
      @RequestParam(defaultValue = "latest") String sort) {
    return workService.listPublicWorks(sort);
  }

  @GetMapping("/mine")
  public List<Map<String, Object>> listMyWorks() {
    return workService.listMyWorks();
  }

  @GetMapping("/public/page")
  public Map<String, Object> publicPage(
      @RequestParam(defaultValue = "latest") String sort,
      @RequestParam(defaultValue = "") String category,
      @RequestParam(defaultValue = "") String keyword,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int size) {
    return workService.publicPage(sort, category, keyword, page, size);
  }

  @GetMapping("/favorites")
  public List<Map<String, Object>> listMyFavorites() {
    return workService.listMyFavorites();
  }

  // ============================================================
  // 作品详情（含评论数、收藏数、点赞数）
  // GET /api/works/{workId}/detail
  // ============================================================
  @GetMapping("/{workId}/detail")
  public Map<String, Object> getWorkDetail(@PathVariable Long workId) {
    return workService.getWorkDetail(workId);
  }

  // ============================================================
  // 写入作品并关联分类（存储过程）
  // ============================================================
  @PostMapping("/with-taxonomy")
  public ResponseEntity<Map<String, Object>> addWorkWithTaxonomy(
      @Valid @RequestBody CreateWorkWithTaxonomyRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(workService.addWorkWithTaxonomy(request));
  }

  // ============================================================
  // 切换点赞
  // POST /api/works/{workId}/like
  // ============================================================
  @PostMapping("/{workId}/like")
  public Map<String, Object> toggleLike(
      @PathVariable Long workId,
      @RequestParam(required = false) Long userId) {
    return workService.toggleLike(userId, workId);
  }

  // ============================================================
  // 检查是否已点赞
  // GET /api/works/{workId}/like?userId={userId}
  // ============================================================
  @GetMapping("/{workId}/like")
  public Map<String, Boolean> hasLiked(
      @PathVariable Long workId,
      @RequestParam(required = false) Long userId) {
    return Map.of("liked", workService.hasLiked(userId, workId));
  }

  // ============================================================
  // 切换收藏
  // POST /api/works/{workId}/favorite
  // ============================================================
  @PostMapping("/{workId}/favorite")
  public Map<String, Object> toggleFavorite(
      @PathVariable Long workId,
      @RequestParam(required = false) Long userId) {
    return workService.toggleFavorite(userId, workId);
  }

  // ============================================================
  // 检查是否已收藏
  // GET /api/works/{workId}/favorite?userId={userId}
  // ============================================================
  @GetMapping("/{workId}/favorite")
  public Map<String, Boolean> hasFavorited(
      @PathVariable Long workId,
      @RequestParam(required = false) Long userId) {
    return Map.of("favorited", workService.hasFavorited(userId, workId));
  }
}
