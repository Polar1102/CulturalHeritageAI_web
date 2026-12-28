-- Run once on a clean schema, after 01, 06, 02 and 03. This replaces 07 for frontend integration.
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO users (user_id, username, password, role) VALUES
  (101, 'demo_visitor',  '$2a$10$b0X0PShSzNoqkfGc/c4MDubEdkLvgIe.l3ktdPbaFkv8AhcbDjMoK', 'visitor'),
  (102, 'demo_designer', '$2a$10$a.KXMnBQH9LnbR1ILv075.Ehz.7GVlHW2nm5D/86Rc9AGAEXjMbrq', 'designer'),
  (103, 'demo_expert',   '$2a$10$vpNFmfrXvgNzT.nfoQHhVeV1jHJiTjc1wPnV4MW18X2k6e4I821by', 'expert'),
  (104, 'demo_admin',    '$2a$10$ZJCvUZ9OA2328OmWQA5Hb.nd/I5J96VI0HVPb4TVtloHR4GT6Bm0q', 'admin');

INSERT INTO taxonomy (tax_id, name, category, level, cultural_meaning, description)
VALUES (101, '青花', 'porcelain', 1, '瓷器装饰工艺', '以钴料绘制纹饰的釉下彩');

INSERT INTO works (work_id, user_id, title, category, image_path, description, is_public)
VALUES (101, 102, '青花瓷展示样例', 'porcelain', '/login/porcelain.png', '供作品和搜索接口联调', TRUE);

INSERT INTO work_taxonomy (work_id, tax_id) VALUES (101, 101);

INSERT INTO work_comments (comment_id, work_id, user_id, content)
VALUES (101, 101, 101, '这件作品的青花纹样很清晰。');

INSERT INTO work_comments (comment_id, work_id, user_id, parent_id, content)
VALUES (102, 101, 102, 101, '谢谢，示例图可用于接口联调。');

COMMIT;
