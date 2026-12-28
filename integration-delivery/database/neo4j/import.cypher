// Neo4j 5.x import script. Place CSV files in the Neo4j import directory.
// Expected files: works.csv, taxonomy.csv, artisans.csv, kilns.csv,
// culture_concepts.csv, work_taxonomy.csv, work_artisans.csv, work_kilns.csv,
// taxonomy_concepts.csv, taxonomy_similarity.csv,
// embroidery_types.csv, stitches.csv, facepaint_patterns.csv, colors.csv,
// work_stitches.csv, work_facepaint.csv, work_colors.csv, work_influences.csv.

CREATE CONSTRAINT work_id IF NOT EXISTS FOR (w:Work) REQUIRE w.work_id IS UNIQUE;
CREATE CONSTRAINT taxonomy_id IF NOT EXISTS FOR (t:Taxonomy) REQUIRE t.tax_id IS UNIQUE;
CREATE CONSTRAINT artisan_id IF NOT EXISTS FOR (a:Artisan) REQUIRE a.artisan_id IS UNIQUE;
CREATE CONSTRAINT kiln_id IF NOT EXISTS FOR (k:Kiln) REQUIRE k.kiln_id IS UNIQUE;
CREATE CONSTRAINT concept_id IF NOT EXISTS FOR (c:CultureConcept) REQUIRE c.concept_id IS UNIQUE;
CREATE CONSTRAINT embtype_id IF NOT EXISTS FOR (e:EmbroideryType) REQUIRE e.emb_type_id IS UNIQUE;
CREATE CONSTRAINT stitch_id IF NOT EXISTS FOR (s:Stitch) REQUIRE s.stitch_id IS UNIQUE;
CREATE CONSTRAINT pattern_id IF NOT EXISTS FOR (p:FacepaintPattern) REQUIRE p.pattern_id IS UNIQUE;
CREATE CONSTRAINT color_id IF NOT EXISTS FOR (cl:Color) REQUIRE cl.color_id IS UNIQUE;

// ---- 基础节点 ----
LOAD CSV WITH HEADERS FROM 'file:///works.csv' AS row
MERGE (w:Work {work_id: toInteger(row.work_id)})
SET w.title = row.title,
    w.category = row.category,
    w.image_url = row.image_path,
    w.description = row.description,
    w.is_public = row.is_public = '1';

LOAD CSV WITH HEADERS FROM 'file:///taxonomy.csv' AS row
MERGE (t:Taxonomy {tax_id: toInteger(row.tax_id)})
SET t.name = row.name,
    t.category = row.category,
    t.level = toInteger(row.level),
    t.meaning = row.cultural_meaning,
    t.description = row.description;

LOAD CSV WITH HEADERS FROM 'file:///artisans.csv' AS row
MERGE (a:Artisan {artisan_id: toInteger(row.artisan_id)})
SET a.name = row.name,
    a.category = row.category,
    a.dynasty = row.dynasty,
    a.bio = row.bio;

LOAD CSV WITH HEADERS FROM 'file:///kilns.csv' AS row
MERGE (k:Kiln {kiln_id: toInteger(row.kiln_id)})
SET k.name = row.name,
    k.location = row.location,
    k.description = row.description;

LOAD CSV WITH HEADERS FROM 'file:///culture_concepts.csv' AS row
MERGE (c:CultureConcept {concept_id: toInteger(row.concept_id)})
SET c.name = row.name,
    c.type = row.type,
    c.description = row.description;

// ---- 新增节点：刺绣 ----
LOAD CSV WITH HEADERS FROM 'file:///embroidery_types.csv' AS row
MERGE (e:EmbroideryType {emb_type_id: toInteger(row.emb_type_id)})
SET e.name = row.name,
    e.region = row.region,
    e.description = row.description;

LOAD CSV WITH HEADERS FROM 'file:///stitches.csv' AS row
MERGE (s:Stitch {stitch_id: toInteger(row.stitch_id)})
SET s.name = row.name,
    s.difficulty = row.difficulty,
    s.description = row.description;

// ---- 新增节点：脸谱 ----
LOAD CSV WITH HEADERS FROM 'file:///facepaint_patterns.csv' AS row
MERGE (p:FacepaintPattern {pattern_id: toInteger(row.pattern_id)})
SET p.name = row.name,
    p.description = row.description,
    p.typical_characters = row.typical_characters;

LOAD CSV WITH HEADERS FROM 'file:///colors.csv' AS row
MERGE (cl:Color {color_id: toInteger(row.color_id)})
SET cl.name = row.name,
    cl.symbolic = row.symbolic,
    cl.description = row.description;

// ---- 基础关系 ----
LOAD CSV WITH HEADERS FROM 'file:///work_taxonomy.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (t:Taxonomy {tax_id: toInteger(row.tax_id)})
MERGE (w)-[:BELONGS_TO]->(t);

LOAD CSV WITH HEADERS FROM 'file:///work_artisans.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (a:Artisan {artisan_id: toInteger(row.artisan_id)})
MERGE (w)-[r:HAS_ARTISAN]->(a)
SET r.relation_type = coalesce(row.relation_type, 'creator');

LOAD CSV WITH HEADERS FROM 'file:///work_kilns.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (k:Kiln {kiln_id: toInteger(row.kiln_id)})
MERGE (w)-[:FROM_KILN]->(k);

LOAD CSV WITH HEADERS FROM 'file:///taxonomy_concepts.csv' AS row
MATCH (t:Taxonomy {tax_id: toInteger(row.tax_id)})
MATCH (c:CultureConcept {concept_id: toInteger(row.concept_id)})
MERGE (t)-[r:SYMBOLIZES]->(c)
SET r.confidence = toFloat(coalesce(row.confidence, '1.0'));

LOAD CSV WITH HEADERS FROM 'file:///taxonomy_similarity.csv' AS row
MATCH (source:Taxonomy {tax_id: toInteger(row.source_tax_id)})
MATCH (target:Taxonomy {tax_id: toInteger(row.target_tax_id)})
MERGE (source)-[r:CROSS_CATEGORY_SIMILAR]->(target)
SET r.similarity_reason = row.similarity_reason,
    r.score = toFloat(coalesce(row.score, '1.0'));

// ---- 新增关系：刺绣 ----
LOAD CSV WITH HEADERS FROM 'file:///work_stitches.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (s:Stitch {stitch_id: toInteger(row.stitch_id)})
MERGE (w)-[:USES_STITCH]->(s);

// ---- 新增关系：脸谱 ----
LOAD CSV WITH HEADERS FROM 'file:///work_facepaint.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (p:FacepaintPattern {pattern_id: toInteger(row.pattern_id)})
MERGE (w)-[:HAS_FACEPAINT]->(p);

LOAD CSV WITH HEADERS FROM 'file:///work_colors.csv' AS row
MATCH (w:Work {work_id: toInteger(row.work_id)})
MATCH (cl:Color {color_id: toInteger(row.color_id)})
MERGE (w)-[:USES_COLOR]->(cl);

// ---- 新增关系：传承 ----
LOAD CSV WITH HEADERS FROM 'file:///work_influences.csv' AS row
MATCH (source:Work {work_id: toInteger(row.source_work_id)})
MATCH (target:Work {work_id: toInteger(row.target_work_id)})
MERGE (source)-[r:INFLUENCED_BY]->(target)
SET r.description = coalesce(row.relation_description, '');
