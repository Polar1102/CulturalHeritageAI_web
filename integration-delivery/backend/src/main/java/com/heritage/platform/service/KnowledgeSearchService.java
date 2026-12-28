package com.heritage.platform.service;

import com.heritage.platform.dto.KnowledgeSearchResult;
import com.heritage.platform.search.KnowledgeDocument;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

@Service
public class KnowledgeSearchService {

  private final ElasticsearchOperations elasticsearchOperations;
  private final WorkService workService;

  public KnowledgeSearchService(ElasticsearchOperations elasticsearchOperations, WorkService workService) {
    this.elasticsearchOperations = elasticsearchOperations;
    this.workService = workService;
  }

  public List<KnowledgeSearchResult> search(String queryText, int limit) {
    int pageSize = Math.max(1, Math.min(limit, 50));
    NativeSearchQuery query = new NativeSearchQueryBuilder()
        .withQuery(QueryBuilders.multiMatchQuery(queryText)
            .field("name", 3.0f)
            .field("description")
            .field("cultural_meaning")
            .field("tags"))
        .withPageable(PageRequest.of(0, pageSize))
        .build();

    SearchHits<KnowledgeDocument> hits = elasticsearchOperations.search(query, KnowledgeDocument.class);
    Set<Long> visibleWorkIds = new HashSet<>(workService.publicWorkIds());
    return hits.stream()
        .filter(hit -> !"work".equals(hit.getContent().getEntityType())
            || visibleWorkIds.contains(hit.getContent().getEntityId()))
        .map(this::toResult)
        .toList();
  }

  private KnowledgeSearchResult toResult(SearchHit<KnowledgeDocument> hit) {
    KnowledgeDocument document = hit.getContent();
    return new KnowledgeSearchResult(
        document.getEntityType(),
        document.getEntityId(),
        document.getName(),
        document.getCategory(),
        document.getDescription(),
        document.getCulturalMeaning(),
        document.getTags(),
        hit.getScore());
  }
}
