package com.heritage.platform.service;

import java.util.Collection;
import java.util.Map;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;

@Service
public class GraphService {

  private final Neo4jClient neo4jClient;
  private final WorkService workService;

  public GraphService(Neo4jClient neo4jClient, WorkService workService) {
    this.neo4jClient = neo4jClient;
    this.workService = workService;
  }

  public Collection<Map<String, Object>> worksByPatternName(String patternName) {
    return neo4jClient.query("""
        MATCH (w:Work)-[:BELONGS_TO]->(t:Taxonomy)
        WHERE t.name = $patternName AND w.work_id IN $publicIds
        RETURN
          w.category AS category,
          count(w) AS work_count,
          collect({
            work_id: w.work_id,
            title: w.title,
            image_url: w.image_url
          }) AS works
        ORDER BY work_count DESC, category
        """)
        .bind(patternName).to("patternName")
        .bind(workService.publicWorkIds()).to("publicIds")
        .fetch()
        .all();
  }

  public Collection<Map<String, Object>> subgraphForWork(Long workId, int depth) {
    int safeDepth = Math.max(1, Math.min(depth, 2));
    return neo4jClient.query("""
        MATCH path = (w:Work {work_id: $workId})-[*1..%d]-(n)
        WHERE all(node IN nodes(path) WHERE NOT ('Work' IN labels(node)) OR node.work_id IN $publicIds)
        WITH collect(path) AS paths
        UNWIND paths AS path
        UNWIND nodes(path) AS node
        WITH paths, collect(DISTINCT {
          id: coalesce(node.work_id, node.tax_id, node.artisan_id, node.kiln_id, node.concept_id,
                       node.emb_type_id, node.stitch_id, node.pattern_id, node.color_id),
          graph_id: elementId(node),
          labels: labels(node),
          properties: properties(node)
        }) AS nodes
        UNWIND paths AS path
        UNWIND relationships(path) AS rel
        WITH nodes, collect(DISTINCT {
            id: id(rel),
            type: type(rel),
            graph_source: elementId(startNode(rel)),
            graph_target: elementId(endNode(rel)),
            source: coalesce(startNode(rel).work_id, startNode(rel).tax_id, startNode(rel).artisan_id, startNode(rel).kiln_id, startNode(rel).concept_id,
                             startNode(rel).emb_type_id, startNode(rel).stitch_id, startNode(rel).pattern_id, startNode(rel).color_id),
            target: coalesce(endNode(rel).work_id, endNode(rel).tax_id, endNode(rel).artisan_id, endNode(rel).kiln_id, endNode(rel).concept_id,
                             endNode(rel).emb_type_id, endNode(rel).stitch_id, endNode(rel).pattern_id, endNode(rel).color_id),
            properties: properties(rel)
        }) AS relationships
        RETURN {nodes: nodes, relationships: relationships} AS graph
        """.formatted(safeDepth))
        .bind(workId).to("workId")
        .bind(workService.publicWorkIds()).to("publicIds")
        .fetch()
        .all();
  }

  public Collection<Map<String, Object>> crossCategorySimilar(String name) {
    return neo4jClient.query("""
        MATCH (source:Taxonomy {name: $name})-[r:CROSS_CATEGORY_SIMILAR]-(target:Taxonomy)
        WHERE source.category <> target.category
        OPTIONAL MATCH (w:Work)-[:BELONGS_TO]->(target)
        WHERE w.work_id IN $publicIds
        RETURN
          source.name AS source_name,
          source.category AS source_category,
          target.name AS target_name,
          target.category AS target_category,
          r.similarity_reason AS similarity_reason,
          collect(DISTINCT {
            work_id: w.work_id,
            title: w.title,
            category: w.category,
            image_url: w.image_url
          }) AS related_works
        ORDER BY target.category, target.name
        """)
        .bind(name).to("name")
        .bind(workService.publicWorkIds()).to("publicIds")
        .fetch()
        .all();
  }

  public Collection<Map<String, Object>> shortestPath(String from, String to) {
    return neo4jClient.query("""
        MATCH (start)
        WHERE (start:Work AND start.title = $from) OR (start:Taxonomy AND start.name = $from)
        MATCH (target:CultureConcept {name: $to})
        MATCH path = shortestPath((start)-[*1..6]-(target))
        WHERE all(node IN nodes(path) WHERE NOT ('Work' IN labels(node)) OR node.work_id IN $publicIds)
        RETURN
          [node IN nodes(path) | {
            labels: labels(node),
            properties: properties(node)
          }] AS nodes,
          [rel IN relationships(path) | type(rel)] AS relationship_types,
          length(path) AS hops
        """)
        .bind(from).to("from")
        .bind(to).to("to")
        .bind(workService.publicWorkIds()).to("publicIds")
        .fetch()
        .all();
  }
}
