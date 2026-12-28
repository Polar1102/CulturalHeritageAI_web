package com.heritage.platform.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.heritage.platform.service.CommentService;
import com.heritage.platform.service.AiModelService;
import com.heritage.platform.service.CrudService;
import com.heritage.platform.service.GraphService;
import com.heritage.platform.service.KnowledgeSearchService;
import com.heritage.platform.service.RecognitionHistoryService;
import com.heritage.platform.service.StatisticsService;
import com.heritage.platform.service.WorkService;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({
    CrudController.class,
    WorkController.class,
    StatisticsController.class,
    RecognitionHistoryController.class,
    GraphController.class,
    SearchController.class,
    CommentController.class,
    AuthController.class,
    FileUploadController.class,
    RecognitionController.class,
    AdminController.class,
    DataSyncController.class,
    ApiExceptionHandler.class
})
@AutoConfigureMockMvc(addFilters = false)
class ControllerRouteTest {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private CrudService crudService;

  @MockBean
  private WorkService workService;

  @MockBean
  private StatisticsService statisticsService;

  @MockBean
  private RecognitionHistoryService recognitionHistoryService;

  @MockBean
  private GraphService graphService;

  @MockBean
  private KnowledgeSearchService knowledgeSearchService;

  @MockBean
  private CommentService commentService;

  @MockBean
  private com.heritage.platform.service.FileStorageService fileStorageService;

  @MockBean
  private com.heritage.platform.service.AiModelService aiModelService;

  @MockBean
  private com.heritage.platform.service.DataSyncService dataSyncService;

  @MockBean
  private com.heritage.platform.security.JwtUtil jwtUtil;

  @MockBean
  private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

  @MockBean
  private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

  @Test
  void recognitionReplayPreservesPredictionAndAvoidsCallingModelAgain() throws Exception {
    var imagePath = "/uploads/2026/12/28/test.png";
    var query = """
        SELECT task_id, image_path, specified_category, results_json FROM recognition_tasks
        WHERE user_id = ? AND request_id = ?
        """;
    when(jdbcTemplate.queryForList(query, 42L, "test-request")).thenReturn(java.util.List.of(Map.of(
        "task_id", 7L, "image_path", imagePath, "specified_category", "facepaint",
        "results_json", """
            {"category":"脸谱","scoreType":"uncalibrated_estimate",
             "results":[{"path":"整脸/红色/关羽","confidence":0.92}]}
            """)));
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(new UsernamePasswordAuthenticationToken(42L, null));
    SecurityContextHolder.setContext(context);
    try {
      mockMvc.perform(post("/api/recognition/upload")
              .param("imageUrl", imagePath).param("category", "facepaint").param("requestId", "test-request"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("success"))
          .andExpect(jsonPath("$.category").value("脸谱"))
          .andExpect(jsonPath("$.scoreType").value("uncalibrated_estimate"))
          .andExpect(jsonPath("$.results[0].path").value("整脸/红色/关羽"))
          .andExpect(jsonPath("$.results[0].confidence").value(0.92));
      mockMvc.perform(post("/api/recognition/upload")
              .param("imageUrl", "/uploads/other.png").param("category", "facepaint").param("requestId", "test-request"))
          .andExpect(status().isConflict());
      verifyNoInteractions(aiModelService);
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  @Test
  void searchKnowledgeRouteIsAvailable() throws Exception {
    mockMvc.perform(get("/api/search/knowledge").param("q", "青花"))
        .andExpect(status().isOk());
  }

  @Test
  void addWorkWithTaxonomyRouteIsAvailable() throws Exception {
    when(workService.addWorkWithTaxonomy(any())).thenReturn(Map.of("work_id", 1L));

    mockMvc.perform(post("/api/works/with-taxonomy")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "userId": 1,
                  "title": "青花缠枝莲纹梅瓶",
                  "category": "porcelain",
                  "imagePath": "/uploads/work-1.jpg",
                  "taxonomyIds": [10, 11]
                }
                """))
        .andExpect(status().isCreated());
  }

  @Test
  void crudListRouteIsAvailable() throws Exception {
    mockMvc.perform(get("/api/users"))
        .andExpect(status().isOk());
  }

  // ============================================================
  // 新增 CRUD 资源路由测试
  // ============================================================
  @Test
  void newCrudRoutesAreAvailable() throws Exception {
    mockMvc.perform(get("/api/comments"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/favorites"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/likes"))
        .andExpect(status().isOk());
  }

  // ============================================================
  // 作品列表与详情路由测试
  // ============================================================
  @Test
  void workListAndDetailRoutesAreAvailable() throws Exception {
    when(workService.listPublicWorks(anyString())).thenReturn(Collections.emptyList());

    mockMvc.perform(get("/api/works/public").param("sort", "latest"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/works/public").param("sort", "popular"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/works/public").param("sort", "favorites"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/works/{workId}/detail", 1))
        .andExpect(status().isOk());
  }

  // ============================================================
  // 点赞与收藏路由测试
  // ============================================================
  @Test
  void likeAndFavoriteRoutesAreAvailable() throws Exception {
    when(workService.toggleLike(anyLong(), anyLong())).thenReturn(Map.of("action", "liked"));
    when(workService.toggleFavorite(anyLong(), anyLong())).thenReturn(Map.of("action", "favorited"));
    when(workService.hasLiked(anyLong(), anyLong())).thenReturn(true);
    when(workService.hasFavorited(anyLong(), anyLong())).thenReturn(false);

    mockMvc.perform(post("/api/works/{workId}/like", 1).param("userId", "1"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/works/{workId}/like", 1).param("userId", "1"))
        .andExpect(status().isOk());
    mockMvc.perform(post("/api/works/{workId}/favorite", 1).param("userId", "1"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/works/{workId}/favorite", 1).param("userId", "1"))
        .andExpect(status().isOk());
  }

  // ============================================================
  // 评论路由测试
  // ============================================================
  @Test
  void commentRoutesAreAvailable() throws Exception {
    when(commentService.listTopLevelComments(anyLong())).thenReturn(Collections.emptyList());
    when(commentService.listReplies(anyLong())).thenReturn(Collections.emptyList());

    mockMvc.perform(get("/api/works/{workId}/comments", 1))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/comments/{commentId}/replies", 1))
        .andExpect(status().isOk());
  }

  @Test
  void graphRoutesAreAvailable() throws Exception {
    mockMvc.perform(get("/api/graph/patterns/{name}/works", "云纹"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/graph/works/{workId}/subgraph", 1).param("depth", "2"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/graph/cross-category").param("name", "龙纹"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/graph/shortest-path").param("from", "关羽脸谱").param("to", "忠勇"))
        .andExpect(status().isOk());
  }

  // ============================================================
  // 新增控制器路由测试
  // ============================================================
  @Test
  void authRoutesAreAvailable() throws Exception {
    when(passwordEncoder.encode(any())).thenReturn("encoded-password");
    when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    when(jwtUtil.generateToken(anyLong(), anyString(), anyString())).thenReturn("mock-jwt-token");
    when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class), anyString()))
        .thenReturn(0); // no existing user
    when(jdbcTemplate.queryForMap(anyString(), anyString()))
        .thenReturn(Map.of("user_id", 1L, "username", "test", "role", "visitor", "password", "encoded-password", "enabled", true));

    mockMvc.perform(post("/api/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"testuser\",\"password\":\"123456\"}"))
        .andExpect(status().isOk());
    mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"testuser\",\"password\":\"123456\"}"))
        .andExpect(status().isOk());
  }

  @Test
  void adminRoutesAreAvailable() throws Exception {
    mockMvc.perform(get("/api/admin/retraining-queue"))
        .andExpect(status().isOk());
    mockMvc.perform(get("/api/admin/knowledge-reviews"))
        .andExpect(status().isOk());
  }

  @Test
  void uploadRouteIsAvailable() throws Exception {
    when(fileStorageService.store(any())).thenReturn("/uploads/test.jpg");

    mockMvc.perform(multipart("/api/upload")
            .file("file", "test-content".getBytes()))
        .andExpect(status().isOk());
  }

  @Test
  void syncRouteIsAvailable() throws Exception {
    when(dataSyncService.syncAll()).thenReturn(Map.of("works", 0));

    mockMvc.perform(post("/api/admin/sync-to-es"))
        .andExpect(status().isOk());
  }
}
