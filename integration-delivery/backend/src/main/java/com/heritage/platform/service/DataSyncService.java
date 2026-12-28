package com.heritage.platform.service;

import com.heritage.platform.search.KnowledgeDocument;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.index.Settings;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DataSyncService {

  private static final Logger log = LoggerFactory.getLogger(DataSyncService.class);

  private final JdbcTemplate jdbcTemplate;
  private final ElasticsearchOperations elasticsearchOperations;

  public DataSyncService(JdbcTemplate jdbcTemplate,
                         ElasticsearchOperations elasticsearchOperations) {
    this.jdbcTemplate = jdbcTemplate;
    this.elasticsearchOperations = elasticsearchOperations;
  }

  /**
   * 全量同步 work / taxonomy / artisan / culture_concept 到 knowledge_index。
   * 返回每个实体类型的写入数量。
   */
  public Map<String, Object> syncAll() {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("works", syncWorks());
    result.put("taxonomy", syncTaxonomy());
    result.put("artisans", syncArtisans());
    result.put("culture_concepts", syncCultureConcepts());
    result.put("synced_at", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    return result;
  }

  public void refreshWorks() {
    syncWorks();
    elasticsearchOperations.indexOps(KnowledgeDocument.class).refresh();
  }

  // ============================================================
  // works → entity_type = "work"
  // ============================================================
  private int syncWorks() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
        SELECT
          work_id    AS entity_id,
          title      AS name,
          category,
          description,
          created_at
        FROM works
        WHERE is_public = TRUE
        """);

    List<KnowledgeDocument> docs = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      KnowledgeDocument doc = new KnowledgeDocument();
      doc.setId("work-" + row.get("entity_id"));
      doc.setEntityType("work");
      doc.setEntityId(toLong(row.get("entity_id")));
      doc.setName(string(row.get("name")));
      doc.setCategory(string(row.get("category")));
      doc.setDescription(string(row.get("description")));
      doc.setCreatedAt(dateString(row.get("created_at")));
      // works 表没有 cultural_meaning 和 tags
      docs.add(doc);
    }
    return bulkIndex(docs);
  }

  // ============================================================
  // taxonomy → entity_type = "taxonomy"
  // ============================================================
  private int syncTaxonomy() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
        SELECT
          tax_id           AS entity_id,
          name,
          category,
          description,
          cultural_meaning,
          created_at
        FROM taxonomy
        """);

    List<KnowledgeDocument> docs = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      KnowledgeDocument doc = new KnowledgeDocument();
      doc.setId("taxonomy-" + row.get("entity_id"));
      doc.setEntityType("taxonomy");
      doc.setEntityId(toLong(row.get("entity_id")));
      doc.setName(string(row.get("name")));
      doc.setCategory(string(row.get("category")));
      doc.setDescription(string(row.get("description")));
      doc.setCulturalMeaning(string(row.get("cultural_meaning")));
      doc.setCreatedAt(dateString(row.get("created_at")));
      docs.add(doc);
    }
    return bulkIndex(docs);
  }

  // ============================================================
  // artisans → entity_type = "artisan"
  // ============================================================
  private int syncArtisans() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
        SELECT
          artisan_id AS entity_id,
          name,
          category,
          bio        AS description,
          dynasty,
          created_at
        FROM artisans
        """);

    List<KnowledgeDocument> docs = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      KnowledgeDocument doc = new KnowledgeDocument();
      doc.setId("artisan-" + row.get("entity_id"));
      doc.setEntityType("artisan");
      doc.setEntityId(toLong(row.get("entity_id")));
      doc.setName(string(row.get("name")));
      doc.setCategory(string(row.get("category")));
      doc.setDescription(string(row.get("description")));
      doc.setCreatedAt(dateString(row.get("created_at")));
      // 把 dynasty 放入 tags 方便搜索
      String dynasty = string(row.get("dynasty"));
      if (dynasty != null && !dynasty.isBlank()) {
        doc.setTags(List.of(dynasty));
      }
      docs.add(doc);
    }
    return bulkIndex(docs);
  }

  // ============================================================
  // culture_concepts → entity_type = "culture_concept"
  // ============================================================
  private int syncCultureConcepts() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
        SELECT
          concept_id AS entity_id,
          name,
          type       AS category,
          description,
          created_at
        FROM culture_concepts
        """);

    List<KnowledgeDocument> docs = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      KnowledgeDocument doc = new KnowledgeDocument();
      doc.setId("concept-" + row.get("entity_id"));
      doc.setEntityType("culture_concept");
      doc.setEntityId(toLong(row.get("entity_id")));
      doc.setName(string(row.get("name")));
      doc.setCategory(string(row.get("category")));
      doc.setDescription(string(row.get("description")));
      doc.setCreatedAt(dateString(row.get("created_at")));
      docs.add(doc);
    }
    return bulkIndex(docs);
  }

  // ============================================================
  // 批量写入 ES，失败的单条跳过
  // ============================================================
  private int bulkIndex(List<KnowledgeDocument> documents) {
    if (documents.isEmpty()) {
      return 0;
    }

    int successCount = 0;
    List<IndexQuery> queries = new ArrayList<>();

    for (KnowledgeDocument doc : documents) {
      try {
        queries.add(new IndexQueryBuilder()
            .withId(doc.getId())
            .withObject(doc)
            .build());
      } catch (Exception ignored) {
        log.warn("Failed to build IndexQuery for document {}", doc.getId());
      }
    }

    try {
      elasticsearchOperations.bulkIndex(queries, KnowledgeDocument.class);
      successCount = queries.size();
      log.info("Indexed {} documents", successCount);
    } catch (Exception ex) {
      log.error("Bulk index failed: {}", ex.getMessage());
      // fallback: 逐条写入
      for (IndexQuery query : queries) {
        try {
          elasticsearchOperations.index(query, IndexCoordinates.of("knowledge_index"));
          successCount++;
        } catch (Exception e) {
          log.warn("Failed to index document {}: {}", query.getId(), e.getMessage());
        }
      }
    }

    return successCount;
  }

  // ============================================================
  // 辅助方法
  // ============================================================
  private String string(Object value) {
    if (value == null) {
      return null;
    }
    String s = value.toString().trim();
    return s.isEmpty() ? null : s;
  }

  private Long toLong(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number num) {
      return num.longValue();
    }
    try {
      return Long.parseLong(value.toString());
    } catch (NumberFormatException ignored) {
      return null;
    }
  }

  private String dateString(Object value) {
    if (value == null) {
      return null;
    }
    String s = value.toString();
    // MySQL DATETIME likes "2025-06-01 10:30:00.0" → normalize
    return s.length() > 19 ? s.substring(0, 19) : s;
  }
}
