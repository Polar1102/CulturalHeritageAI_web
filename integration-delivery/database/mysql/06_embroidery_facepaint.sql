-- 刺绣与脸谱细粒度分类表
-- 补充 Neo4j 图模型中 EmbroideryType / Stitch / FacepaintPattern / Color 四种节点的源数据表

-- ============================================================
-- 绣种表（苏绣、湘绣、粤绣、蜀绣等）
-- ============================================================
CREATE TABLE IF NOT EXISTS embroidery_types (
  emb_type_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL UNIQUE,
  region VARCHAR(100) COMMENT '发源地',
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 针法表（平针绣、乱针绣、打籽绣等）
-- ============================================================
CREATE TABLE IF NOT EXISTS stitches (
  stitch_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL UNIQUE,
  difficulty ENUM('easy','medium','hard') NOT NULL DEFAULT 'medium',
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_stitches_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 脸谱谱式表（整脸、三块瓦脸、十字门脸等）
-- ============================================================
CREATE TABLE IF NOT EXISTS facepaint_patterns (
  pattern_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL UNIQUE,
  description TEXT,
  typical_characters TEXT COMMENT '代表人物角色',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 颜色表（脸谱主色）
-- ============================================================
CREATE TABLE IF NOT EXISTS colors (
  color_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(30) NOT NULL UNIQUE,
  symbolic VARCHAR(100) COMMENT '象征意义（如红色=忠勇）',
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品-针法关联表（刺绣作品使用了哪些针法）
-- ============================================================
CREATE TABLE IF NOT EXISTS work_stitches (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  stitch_id BIGINT NOT NULL,
  CONSTRAINT fk_work_stitches_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_stitches_stitch FOREIGN KEY (stitch_id) REFERENCES stitches(stitch_id),
  UNIQUE KEY uk_work_stitch (work_id, stitch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品-谱式关联表（脸谱作品属于哪种谱式）
-- ============================================================
CREATE TABLE IF NOT EXISTS work_facepaint (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  pattern_id BIGINT NOT NULL,
  CONSTRAINT fk_work_facepaint_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_facepaint_pattern FOREIGN KEY (pattern_id) REFERENCES facepaint_patterns(pattern_id),
  UNIQUE KEY uk_work_pattern (work_id, pattern_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品-颜色关联表（脸谱作品使用了哪些颜色）
-- ============================================================
CREATE TABLE IF NOT EXISTS work_colors (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  color_id BIGINT NOT NULL,
  CONSTRAINT fk_work_colors_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_colors_color FOREIGN KEY (color_id) REFERENCES colors(color_id),
  UNIQUE KEY uk_work_color (work_id, color_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品传承关系表（INFLUENCED_BY）
-- ============================================================
CREATE TABLE IF NOT EXISTS work_influences (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  source_work_id BIGINT NOT NULL,
  target_work_id BIGINT NOT NULL,
  relation_description VARCHAR(255),
  CONSTRAINT fk_influences_source FOREIGN KEY (source_work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_influences_target FOREIGN KEY (target_work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  UNIQUE KEY uk_work_influence (source_work_id, target_work_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 知识条目审核表
-- ============================================================
CREATE TABLE IF NOT EXISTS knowledge_reviews (
  review_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  submitter_id BIGINT NOT NULL,
  reviewer_id BIGINT,
  entity_type VARCHAR(50) NOT NULL COMMENT 'taxonomy/artisan/concept 等',
  entity_id BIGINT,
  proposed_content JSON COMMENT '提交的新内容',
  status ENUM('pending','approved','rejected') NOT NULL DEFAULT 'pending',
  review_comment TEXT,
  submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_at DATETIME,
  CONSTRAINT fk_knowledge_review_submitter FOREIGN KEY (submitter_id) REFERENCES users(user_id),
  CONSTRAINT fk_knowledge_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(user_id),
  INDEX idx_knowledge_reviews_status (status, submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 种子数据：刺绣
-- ============================================================
INSERT INTO embroidery_types (name, region, description) VALUES
('苏绣', '江苏苏州', '中国四大名绣之一，以精细雅洁著称'),
('湘绣', '湖南长沙', '以丝绒线绣花，色彩鲜艳'),
('粤绣', '广东广州', '构图饱满，繁而不乱'),
('蜀绣', '四川成都', '针法丰富，色彩明快'),
('汴绣', '河南开封', '继承宋绣传统，古朴典雅'),
('杭绣', '浙江杭州', '线条流畅，色彩柔和');

INSERT INTO stitches (name, difficulty, description) VALUES
('平针绣', 'easy', '基础针法，针脚平行排列'),
('乱针绣', 'hard', '针脚长短不一，营造立体感'),
('打籽绣', 'medium', '线绕成籽扣状固定在布面'),
('锁链绣', 'easy', '形如锁链，线条连贯'),
('纳纱绣', 'medium', '在纱罗上按经纬格点绣制'),
('长短针绣', 'hard', '针脚长短交错，用于渐变过渡');

-- ============================================================
-- 种子数据：脸谱
-- ============================================================
INSERT INTO facepaint_patterns (name, description, typical_characters) VALUES
('整脸', '整个面部涂一种主色，只勾画眉眼的谱式', '关羽(红整脸)、曹操(白整脸)'),
('三块瓦脸', '额头和左右脸颊三块颜色分明', '典韦(黄三块瓦)'),
('十字门脸', '从额头到鼻尖画一条竖线，与左右眼窝横线交叉呈十字', '张飞'),
('六分脸', '主色占面部六成，额顶和脸颊有不同颜色', '黄盖'),
('碎脸', '线条细碎复杂，色彩斑驳', '程咬金');

INSERT INTO colors (name, symbolic, description) VALUES
('红色', '忠勇', '代表忠诚勇敢的英雄人物，如关羽'),
('黑色', '刚正', '代表刚正不阿、铁面无私，如包拯'),
('白色', '奸诈', '代表阴险狡诈的反面人物，如曹操'),
('黄色', '勇猛', '代表勇猛躁烈的武将，如典韦'),
('蓝色', '刚强', '代表刚强勇猛但命运多舛，如窦尔敦'),
('绿色', '侠义', '代表豪杰侠客，如程咬金'),
('紫色', '稳练', '代表稳重老练的正面人物'),
('金色', '神灵', '代表神仙妖怪，如孙悟空');
