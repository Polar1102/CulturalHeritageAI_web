package com.heritage.platform.controller;

import com.heritage.platform.dto.KnowledgeSearchResult;
import com.heritage.platform.service.KnowledgeSearchService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

  private final KnowledgeSearchService knowledgeSearchService;

  public SearchController(KnowledgeSearchService knowledgeSearchService) {
    this.knowledgeSearchService = knowledgeSearchService;
  }

  @GetMapping("/knowledge")
  public List<KnowledgeSearchResult> search(
      @RequestParam("q") String query,
      @RequestParam(defaultValue = "10") int limit) {
    return knowledgeSearchService.search(query, limit);
  }
}
