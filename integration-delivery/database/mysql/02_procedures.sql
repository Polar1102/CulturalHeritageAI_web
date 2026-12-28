-- Stored procedures for core MySQL programming tasks.

DELIMITER $$

DROP PROCEDURE IF EXISTS AddWorkWithTaxonomy $$

CREATE PROCEDURE AddWorkWithTaxonomy(
  IN p_user_id BIGINT,
  IN p_title VARCHAR(100),
  IN p_category VARCHAR(20),
  IN p_image_path VARCHAR(255),
  IN p_description TEXT,
  IN p_is_public BOOLEAN,
  IN p_taxonomy_ids JSON,
  IN p_actor_user_id BIGINT
)
BEGIN
  DECLARE v_work_id BIGINT;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  IF JSON_TYPE(p_taxonomy_ids) <> 'ARRAY' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'p_taxonomy_ids must be a JSON array';
  END IF;

  START TRANSACTION;

  INSERT INTO works (
    user_id,
    title,
    category,
    image_path,
    description,
    is_public
  ) VALUES (
    p_user_id,
    p_title,
    p_category,
    p_image_path,
    p_description,
    COALESCE(p_is_public, TRUE)
  );

  SET v_work_id = LAST_INSERT_ID();

  INSERT INTO work_taxonomy (work_id, tax_id)
  SELECT v_work_id, jt.tax_id
  FROM JSON_TABLE(
    p_taxonomy_ids,
    '$[*]' COLUMNS (tax_id BIGINT PATH '$')
  ) AS jt
  JOIN taxonomy t ON t.tax_id = jt.tax_id;

  INSERT INTO operation_logs (
    actor_user_id,
    action,
    entity_type,
    entity_id,
    details_json
  ) VALUES (
    p_actor_user_id,
    'ADD_WORK_WITH_TAXONOMY',
    'works',
    v_work_id,
    JSON_OBJECT(
      'taxonomy_ids', p_taxonomy_ids,
      'category', p_category,
      'image_path', p_image_path
    )
  );

  COMMIT;

  SELECT v_work_id AS work_id;
END $$

DELIMITER ;

-- ============================================================
-- 点赞切换：已点赞则取消，未点赞则点赞
-- 返回当前状态 (liked / unliked)
-- ============================================================
DELIMITER $$

DROP PROCEDURE IF EXISTS ToggleWorkLike $$

CREATE PROCEDURE ToggleWorkLike(
  IN p_user_id BIGINT,
  IN p_work_id BIGINT
)
BEGIN
  DECLARE v_existing_id BIGINT;

  SELECT like_id INTO v_existing_id
  FROM work_likes
  WHERE user_id = p_user_id AND work_id = p_work_id;

  IF v_existing_id IS NOT NULL THEN
    DELETE FROM work_likes WHERE like_id = v_existing_id;
    SELECT 'unliked' AS action;
  ELSE
    INSERT INTO work_likes (user_id, work_id) VALUES (p_user_id, p_work_id);
    SELECT 'liked' AS action;
  END IF;
END $$

-- ============================================================
-- 收藏切换：已收藏则取消，未收藏则收藏
-- 返回当前状态 (favorited / unfavorited)
-- ============================================================
DROP PROCEDURE IF EXISTS ToggleWorkFavorite $$

CREATE PROCEDURE ToggleWorkFavorite(
  IN p_user_id BIGINT,
  IN p_work_id BIGINT
)
BEGIN
  DECLARE v_existing_id BIGINT;

  SELECT favorite_id INTO v_existing_id
  FROM work_favorites
  WHERE user_id = p_user_id AND work_id = p_work_id;

  IF v_existing_id IS NOT NULL THEN
    DELETE FROM work_favorites WHERE favorite_id = v_existing_id;
    SELECT 'unfavorited' AS action;
  ELSE
    INSERT INTO work_favorites (user_id, work_id) VALUES (p_user_id, p_work_id);
    SELECT 'favorited' AS action;
  END IF;
END $$

DELIMITER ;
