-- CSV export templates for Neo4j import.cypher.
-- Adjust /var/lib/mysql-files/ to a directory allowed by secure_file_priv.
-- Each export includes a header row because import.cypher uses LOAD CSV WITH HEADERS.

SELECT work_id, title, category, image_path, description, is_public
INTO OUTFILE '/var/lib/mysql-files/works.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'title' AS title, 'category' AS category, 'image_path' AS image_path, 'description' AS description, 'is_public' AS is_public
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), title, category, image_path, COALESCE(description, ''), IF(is_public, '1', '0') FROM works
) AS export_rows
ORDER BY sort_order;

SELECT tax_id, parent_id, name, category, level, cultural_meaning, description
INTO OUTFILE '/var/lib/mysql-files/taxonomy.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'tax_id' AS tax_id, 'parent_id' AS parent_id, 'name' AS name, 'category' AS category, 'level' AS level, 'cultural_meaning' AS cultural_meaning, 'description' AS description
  UNION ALL
  SELECT 1, CAST(tax_id AS CHAR), COALESCE(CAST(parent_id AS CHAR), ''), name, category, CAST(level AS CHAR), COALESCE(cultural_meaning, ''), COALESCE(description, '') FROM taxonomy
) AS export_rows
ORDER BY sort_order;

SELECT artisan_id, name, category, dynasty, bio, representative_works
INTO OUTFILE '/var/lib/mysql-files/artisans.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'artisan_id' AS artisan_id, 'name' AS name, 'category' AS category, 'dynasty' AS dynasty, 'bio' AS bio, 'representative_works' AS representative_works
  UNION ALL
  SELECT 1, CAST(artisan_id AS CHAR), name, category, COALESCE(dynasty, ''), COALESCE(bio, ''), COALESCE(representative_works, '') FROM artisans
) AS export_rows
ORDER BY sort_order;

SELECT kiln_id, name, location, description
INTO OUTFILE '/var/lib/mysql-files/kilns.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'kiln_id' AS kiln_id, 'name' AS name, 'location' AS location, 'description' AS description
  UNION ALL
  SELECT 1, CAST(kiln_id AS CHAR), name, COALESCE(location, ''), COALESCE(description, '') FROM kilns
) AS export_rows
ORDER BY sort_order;

SELECT concept_id, name, type, description
INTO OUTFILE '/var/lib/mysql-files/culture_concepts.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'concept_id' AS concept_id, 'name' AS name, 'type' AS type, 'description' AS description
  UNION ALL
  SELECT 1, CAST(concept_id AS CHAR), name, type, COALESCE(description, '') FROM culture_concepts
) AS export_rows
ORDER BY sort_order;

SELECT work_id, tax_id
INTO OUTFILE '/var/lib/mysql-files/work_taxonomy.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'tax_id' AS tax_id
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(tax_id AS CHAR) FROM work_taxonomy
) AS export_rows
ORDER BY sort_order;

SELECT work_id, artisan_id, relation_type
INTO OUTFILE '/var/lib/mysql-files/work_artisans.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'artisan_id' AS artisan_id, 'relation_type' AS relation_type
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(artisan_id AS CHAR), relation_type FROM work_artisans
) AS export_rows
ORDER BY sort_order;

SELECT work_id, kiln_id
INTO OUTFILE '/var/lib/mysql-files/work_kilns.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'kiln_id' AS kiln_id
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(kiln_id AS CHAR) FROM work_kilns
) AS export_rows
ORDER BY sort_order;

SELECT tax_id, concept_id, confidence
INTO OUTFILE '/var/lib/mysql-files/taxonomy_concepts.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'tax_id' AS tax_id, 'concept_id' AS concept_id, 'confidence' AS confidence
  UNION ALL
  SELECT 1, CAST(tax_id AS CHAR), CAST(concept_id AS CHAR), CAST(confidence AS CHAR) FROM taxonomy_concepts
) AS export_rows
ORDER BY sort_order;

SELECT source_tax_id, target_tax_id, similarity_reason, score
INTO OUTFILE '/var/lib/mysql-files/taxonomy_similarity.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'source_tax_id' AS source_tax_id, 'target_tax_id' AS target_tax_id, 'similarity_reason' AS similarity_reason, 'score' AS score
  UNION ALL
  SELECT 1, CAST(source_tax_id AS CHAR), CAST(target_tax_id AS CHAR), similarity_reason, CAST(score AS CHAR) FROM taxonomy_similarity
) AS export_rows
ORDER BY sort_order;

-- ============================================================
-- 新增导出：刺绣与脸谱数据
-- ============================================================
SELECT emb_type_id, name, COALESCE(region,'') AS region, COALESCE(description,'') AS description
INTO OUTFILE '/var/lib/mysql-files/embroidery_types.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'emb_type_id' AS emb_type_id, 'name' AS name, 'region' AS region, 'description' AS description
  UNION ALL
  SELECT 1, CAST(emb_type_id AS CHAR), name, COALESCE(region,''), COALESCE(description,'') FROM embroidery_types
) AS export_rows
ORDER BY sort_order;

SELECT stitch_id, name, CAST(difficulty AS CHAR) AS difficulty, COALESCE(description,'') AS description
INTO OUTFILE '/var/lib/mysql-files/stitches.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'stitch_id' AS stitch_id, 'name' AS name, 'difficulty' AS difficulty, 'description' AS description
  UNION ALL
  SELECT 1, CAST(stitch_id AS CHAR), name, CAST(difficulty AS CHAR), COALESCE(description,'') FROM stitches
) AS export_rows
ORDER BY sort_order;

SELECT pattern_id, name, COALESCE(description,'') AS description, COALESCE(typical_characters,'') AS typical_characters
INTO OUTFILE '/var/lib/mysql-files/facepaint_patterns.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'pattern_id' AS pattern_id, 'name' AS name, 'description' AS description, 'typical_characters' AS typical_characters
  UNION ALL
  SELECT 1, CAST(pattern_id AS CHAR), name, COALESCE(description,''), COALESCE(typical_characters,'') FROM facepaint_patterns
) AS export_rows
ORDER BY sort_order;

SELECT color_id, name, COALESCE(symbolic,'') AS symbolic, COALESCE(description,'') AS description
INTO OUTFILE '/var/lib/mysql-files/colors.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'color_id' AS color_id, 'name' AS name, 'symbolic' AS symbolic, 'description' AS description
  UNION ALL
  SELECT 1, CAST(color_id AS CHAR), name, COALESCE(symbolic,''), COALESCE(description,'') FROM colors
) AS export_rows
ORDER BY sort_order;

SELECT work_id, stitch_id
INTO OUTFILE '/var/lib/mysql-files/work_stitches.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'stitch_id' AS stitch_id
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(stitch_id AS CHAR) FROM work_stitches
) AS export_rows
ORDER BY sort_order;

SELECT work_id, pattern_id
INTO OUTFILE '/var/lib/mysql-files/work_facepaint.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'pattern_id' AS pattern_id
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(pattern_id AS CHAR) FROM work_facepaint
) AS export_rows
ORDER BY sort_order;

SELECT work_id, color_id
INTO OUTFILE '/var/lib/mysql-files/work_colors.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'work_id' AS work_id, 'color_id' AS color_id
  UNION ALL
  SELECT 1, CAST(work_id AS CHAR), CAST(color_id AS CHAR) FROM work_colors
) AS export_rows
ORDER BY sort_order;

SELECT source_work_id, target_work_id, COALESCE(relation_description,'') AS relation_description
INTO OUTFILE '/var/lib/mysql-files/work_influences.csv'
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\n'
FROM (
  SELECT 0 AS sort_order, 'source_work_id' AS source_work_id, 'target_work_id' AS target_work_id, 'relation_description' AS relation_description
  UNION ALL
  SELECT 1, CAST(source_work_id AS CHAR), CAST(target_work_id AS CHAR), COALESCE(relation_description,'') FROM work_influences
) AS export_rows
ORDER BY sort_order;
