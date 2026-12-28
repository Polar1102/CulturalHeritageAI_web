package com.heritage.platform.controller;

import com.heritage.platform.service.GraphService;
import java.util.Collection;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/graph")
public class GraphController {

  private final GraphService graphService;

  public GraphController(GraphService graphService) {
    this.graphService = graphService;
  }

  @GetMapping("/patterns/{name}/works")
  public Collection<Map<String, Object>> worksByPattern(@PathVariable String name) {
    return graphService.worksByPatternName(name);
  }

  @GetMapping("/works/{workId}/subgraph")
  public Collection<Map<String, Object>> subgraphForWork(
      @PathVariable Long workId,
      @RequestParam(defaultValue = "2") int depth) {
    return graphService.subgraphForWork(workId, depth);
  }

  @GetMapping("/cross-category")
  public Collection<Map<String, Object>> crossCategorySimilar(@RequestParam String name) {
    return graphService.crossCategorySimilar(name);
  }

  @GetMapping("/shortest-path")
  public Collection<Map<String, Object>> shortestPath(
      @RequestParam String from,
      @RequestParam String to) {
    return graphService.shortestPath(from, to);
  }
}
