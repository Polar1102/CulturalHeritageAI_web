-- Complex query: public work counts for each taxonomy node grouped by category.
SELECT
  t.category,
  t.tax_id,
  t.name,
  t.level,
  COUNT(DISTINCT w.work_id) AS public_work_count
FROM taxonomy t
LEFT JOIN work_taxonomy wt ON wt.tax_id = t.tax_id
LEFT JOIN works w ON w.work_id = wt.work_id AND w.is_public = TRUE
GROUP BY t.category, t.tax_id, t.name, t.level
ORDER BY t.category, t.level, public_work_count DESC, t.name;

-- Complex query: recognition history for one user, newest first.
-- Bind :user_id in application code.
SELECT
  rt.task_id,
  rt.user_id,
  rt.image_path,
  rt.specified_category,
  rt.results_json,
  rt.user_feedback,
  rt.feedback_text,
  rt.user_ip,
  rt.created_at
FROM recognition_tasks rt
WHERE rt.user_id = :user_id
ORDER BY rt.created_at DESC, rt.task_id DESC;

-- ============================================================
-- 公开作品列表（多维度排序）
-- 按热度（浏览数）、收藏数、最新排序
-- Bind :sort_by in application code: 'latest' / 'popular' / 'favorites'
-- ============================================================
SELECT
  w.work_id,
  w.user_id,
  w.title,
  w.category,
  w.image_path,
  w.description,
  w.view_count,
  w.like_count,
  COUNT(DISTINCT wf.favorite_id) AS favorite_count,
  COUNT(DISTINCT wc.comment_id) AS comment_count,
  w.created_at
FROM works w
LEFT JOIN work_favorites wf ON wf.work_id = w.work_id
LEFT JOIN work_comments wc ON wc.work_id = w.work_id AND wc.status = 'visible'
WHERE w.is_public = TRUE
GROUP BY w.work_id
ORDER BY
  CASE WHEN :sort_by = 'favorites' THEN COUNT(DISTINCT wf.favorite_id) END DESC,
  CASE WHEN :sort_by = 'popular'   THEN w.view_count END DESC,
  CASE WHEN :sort_by = 'latest'    THEN w.created_at END DESC,
  w.created_at DESC;

-- ============================================================
-- 作品详情（含评论数、收藏数、点赞数）
-- Bind :work_id in application code.
-- ============================================================
SELECT
  w.work_id,
  w.user_id,
  w.title,
  w.category,
  w.image_path,
  w.description,
  w.is_public,
  w.view_count,
  w.like_count,
  COUNT(DISTINCT wf.favorite_id) AS favorite_count,
  COUNT(DISTINCT wc.comment_id) AS comment_count,
  w.created_at,
  w.updated_at
FROM works w
LEFT JOIN work_favorites wf ON wf.work_id = w.work_id
LEFT JOIN work_comments wc ON wc.work_id = w.work_id AND wc.status = 'visible'
WHERE w.work_id = :work_id
GROUP BY w.work_id;

-- ============================================================
-- 作品评论列表（支持楼中楼，顶层评论按时间排序）
-- 先用顶层评论获取分页，再查询子回复
-- Bind :work_id in application code.
-- ============================================================
SELECT
  wc.comment_id,
  wc.work_id,
  wc.user_id,
  u.username,
  u.avatar,
  wc.parent_id,
  wc.content,
  wc.like_count,
  wc.status,
  wc.created_at,
  wc.updated_at
FROM work_comments wc
JOIN users u ON u.user_id = wc.user_id
WHERE wc.work_id = :work_id
  AND wc.status = 'visible'
  AND wc.parent_id IS NULL
ORDER BY wc.created_at DESC;

-- 子回复查询（按 parent_id 获取）
-- Bind :parent_id in application code.
SELECT
  wc.comment_id,
  wc.work_id,
  wc.user_id,
  u.username,
  u.avatar,
  wc.parent_id,
  wc.content,
  wc.like_count,
  wc.status,
  wc.created_at,
  wc.updated_at
FROM work_comments wc
JOIN users u ON u.user_id = wc.user_id
WHERE wc.parent_id = :parent_id
  AND wc.status = 'visible'
ORDER BY wc.created_at ASC;

-- ============================================================
-- 用户收藏列表
-- Bind :user_id in application code.
-- ============================================================
SELECT
  wf.favorite_id,
  wf.created_at AS favorited_at,
  w.work_id,
  w.title,
  w.category,
  w.image_path,
  w.like_count,
  w.view_count
FROM work_favorites wf
JOIN works w ON w.work_id = wf.work_id
WHERE wf.user_id = :user_id
ORDER BY wf.created_at DESC;
