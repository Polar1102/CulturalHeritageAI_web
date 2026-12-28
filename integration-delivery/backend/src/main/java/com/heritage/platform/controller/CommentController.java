package com.heritage.platform.controller;

import com.heritage.platform.service.CommentService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CommentController {

  private final CommentService commentService;

  public CommentController(CommentService commentService) {
    this.commentService = commentService;
  }

  // ============================================================
  // 作品顶层评论列表
  // GET /api/works/{workId}/comments
  // ============================================================
  @GetMapping("/works/{workId}/comments")
  public List<Map<String, Object>> listComments(@PathVariable Long workId) {
    return commentService.listTopLevelComments(workId);
  }

  // ============================================================
  // 子回复列表
  // GET /api/comments/{commentId}/replies
  // ============================================================
  @GetMapping("/comments/{commentId}/replies")
  public List<Map<String, Object>> listReplies(@PathVariable Long commentId) {
    return commentService.listReplies(commentId);
  }
}
