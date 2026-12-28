-- ============================================================
-- 6.5 测试结果复现 —— 基础测试数据
--
-- 执行顺序：
--   01_schema.sql -> 06_embroidery_facepaint.sql
--   -> 02_procedures.sql -> 03_triggers.sql -> 本文件
--
-- 说明：
--   本文件仅向空库插入 6.5 节截图所对应的最小测试数据，
--   保证主键 ID 与报告截图一致（user_id=1/2、work_id=1/2、
--   tax_id=1/2/3）。所有用户的密码均为 BCrypt("password")。
-- ============================================================

SET NAMES utf8mb4;

-- 测试用户：1=管理员，2=设计师
INSERT INTO users (user_id, username, password, role) VALUES
(1, 'admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'admin'),
(2, 'test',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'designer');

-- 测试分类节点：青花 / 缠枝莲纹 / 梅瓶
INSERT INTO taxonomy (tax_id, parent_id, name, category, level) VALUES
(1, NULL, '青花',     'porcelain', 1),
(2, NULL, '缠枝莲纹', 'porcelain', 2),
(3, NULL, '梅瓶',     'porcelain', 1);

-- 测试作品：work_id=1 用于点赞测试（view_count=1 与截图一致）
INSERT INTO works (work_id, user_id, title, category, image_path, description, is_public, view_count) VALUES
(1, 1, 'test work', 'porcelain', '/uploads/test.jpg', '测试作品',  TRUE, 1),
(2, 2, 'tt',        'porcelain', '/uploads/tt.jpg',   '测试作品2', TRUE, 0);

-- 作品 2 -> 青花，使“分类公开作品统计”结果为 青花=2、梅瓶=1、缠枝莲纹=0
INSERT INTO work_taxonomy (work_id, tax_id) VALUES (2, 1);
