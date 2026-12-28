// Query 1: works using a pattern name, grouped by work category.
:param patternName => '云纹';
MATCH (w:Work)-[:BELONGS_TO]->(t:Taxonomy)
WHERE t.name = $patternName
RETURN
  w.category AS category,
  count(w) AS work_count,
  collect({
    work_id: w.work_id,
    title: w.title,
    image_url: w.image_url
  }) AS works
ORDER BY work_count DESC, category;

// Query 2: two-hop knowledge subgraph for one work, shaped for visualization.
:param workId => 1;
MATCH path = (w:Work {work_id: $workId})-[*1..2]-(n)
WITH collect(path) AS paths
UNWIND paths AS path
UNWIND nodes(path) AS node
WITH paths, collect(DISTINCT {
  id: coalesce(node.work_id, node.tax_id, node.artisan_id, node.kiln_id, node.concept_id, node.emb_type_id, node.stitch_id, node.pattern_id, node.color_id),
  labels: labels(node),
  properties: properties(node)
}) AS nodes
UNWIND paths AS path
UNWIND relationships(path) AS rel
RETURN {
  nodes: nodes,
  relationships: collect(DISTINCT {
    id: id(rel),
    type: type(rel),
    source: coalesce(startNode(rel).work_id, startNode(rel).tax_id, startNode(rel).artisan_id, startNode(rel).kiln_id, startNode(rel).concept_id, startNode(rel).emb_type_id, startNode(rel).stitch_id, startNode(rel).pattern_id, startNode(rel).color_id),
    target: coalesce(endNode(rel).work_id, endNode(rel).tax_id, endNode(rel).artisan_id, endNode(rel).kiln_id, endNode(rel).concept_id, endNode(rel).emb_type_id, endNode(rel).stitch_id, endNode(rel).pattern_id, endNode(rel).color_id),
    properties: properties(rel)
  })
} AS graph;

// Query 3: cross-category similar taxonomy nodes and related works.
:param taxonomyName => '龙纹';
MATCH (source:Taxonomy {name: $taxonomyName})-[r:CROSS_CATEGORY_SIMILAR]-(target:Taxonomy)
WHERE source.category <> target.category
OPTIONAL MATCH (w:Work)-[:BELONGS_TO]->(target)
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
ORDER BY target.category, target.name;

// Query 4: shortest path from one work or taxonomy name to one culture concept.
:param fromName => '关羽脸谱';
:param toConcept => '忠勇';
MATCH (start)
WHERE (start:Work AND start.title = $fromName) OR (start:Taxonomy AND start.name = $fromName)
MATCH (target:CultureConcept {name: $toConcept})
MATCH path = shortestPath((start)-[*1..6]-(target))
RETURN
  [node IN nodes(path) | {
    labels: labels(node),
    properties: properties(node)
  }] AS nodes,
  [rel IN relationships(path) | type(rel)] AS relationship_types,
  length(path) AS hops;

// ============================================================
// Query 5: 查询某绣种的所有作品
// ============================================================
:param embroideryName => '苏绣';
MATCH (w:Work)-[:BELONGS_TO]->(t:Taxonomy)-[:BELONGS_TO*0..1]->(et:EmbroideryType)
WHERE et.name = $embroideryName OR t.name = $embroideryName
RETURN
  w.work_id AS work_id,
  w.title AS title,
  w.image_url AS image_url,
  collect(DISTINCT t.name) AS taxonomy_names
ORDER BY w.title;

// ============================================================
// Query 6: 查询使用了某针法的作品
// ============================================================
:param stitchName => '平针绣';
MATCH (w:Work)-[:USES_STITCH]->(s:Stitch {name: $stitchName})
RETURN
  w.work_id AS work_id,
  w.title AS title,
  w.category AS category,
  w.image_url AS image_url
ORDER BY w.title;

// ============================================================
// Query 7: 查询某种谱式的脸谱作品及其主色
// ============================================================
:param patternName => '整脸';
MATCH (w:Work)-[:HAS_FACEPAINT]->(fp:FacepaintPattern {name: $patternName})
OPTIONAL MATCH (w)-[:USES_COLOR]->(cl:Color)
RETURN
  w.work_id AS work_id,
  w.title AS title,
  fp.name AS pattern,
  collect(DISTINCT {color: cl.name, symbolic: cl.symbolic}) AS colors
ORDER BY w.title;

// ============================================================
// Query 8: 按颜色象征意义查找脸谱角色
// ============================================================
:param symbolic => '忠勇';
MATCH (cl:Color {symbolic: $symbolic})<-[:USES_COLOR]-(w:Work)
OPTIONAL MATCH (w)-[:HAS_FACEPAINT]->(fp:FacepaintPattern)
RETURN
  w.work_id AS work_id,
  w.title AS title,
  cl.name AS color,
  cl.symbolic AS symbolic,
  fp.name AS pattern
ORDER BY w.title;
