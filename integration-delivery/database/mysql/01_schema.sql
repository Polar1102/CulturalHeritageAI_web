-- MySQL 8.0 schema for the heritage recognition and knowledge service.
-- Run this before procedures, triggers, and seed/import scripts.

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  phone VARCHAR(20),
  email VARCHAR(100),
  role ENUM('admin', 'expert', 'designer', 'researcher', 'visitor') NOT NULL DEFAULT 'visitor',
  avatar VARCHAR(255),
  bio TEXT,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS works (
  keywords JSON,
  work_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  category ENUM('porcelain', 'embroidery', 'facepaint') NOT NULL,
  image_path VARCHAR(255) NOT NULL,
  description TEXT,
  is_public BOOLEAN NOT NULL DEFAULT TRUE,
  view_count INT NOT NULL DEFAULT 0,
  like_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_works_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  INDEX idx_works_user_created (user_id, created_at),
  INDEX idx_works_category_public (category, is_public)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS taxonomy (
  tax_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  parent_id BIGINT,
  name VARCHAR(100) NOT NULL,
  category ENUM('porcelain', 'embroidery', 'facepaint') NOT NULL,
  level INT NOT NULL,
  cultural_meaning TEXT,
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_taxonomy_parent FOREIGN KEY (parent_id) REFERENCES taxonomy(tax_id),
  UNIQUE KEY uk_taxonomy_category_parent_name (category, parent_id, name),
  INDEX idx_taxonomy_name (name),
  INDEX idx_taxonomy_category_level (category, level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS work_taxonomy (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  tax_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_work_taxonomy_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_taxonomy_tax FOREIGN KEY (tax_id) REFERENCES taxonomy(tax_id),
  UNIQUE KEY uk_work_taxonomy (work_id, tax_id),
  INDEX idx_work_taxonomy_tax (tax_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recognition_tasks (
  task_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  image_path VARCHAR(255) NOT NULL,
  specified_category ENUM('porcelain', 'embroidery', 'facepaint'),
  request_id VARCHAR(64),
  UNIQUE KEY uq_recognition_request (user_id, request_id),
  results_json JSON NOT NULL,
  user_feedback ENUM('correct', 'partial', 'wrong'),
  feedback_text VARCHAR(255),
  user_ip VARCHAR(45),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_recognition_tasks_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  INDEX idx_recognition_user_created (user_id, created_at),
  INDEX idx_recognition_feedback (user_feedback)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS artisans (
  artisan_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  category ENUM('porcelain', 'embroidery', 'facepaint') NOT NULL,
  dynasty VARCHAR(50),
  bio TEXT,
  representative_works TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_artisans_name (name),
  INDEX idx_artisans_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kilns (
  kiln_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL UNIQUE,
  location VARCHAR(100),
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_kilns_location (location)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS culture_concepts (
  concept_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL UNIQUE,
  type ENUM('auspicious', 'moral', 'historical') NOT NULL,
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_culture_concepts_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS work_artisans (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  artisan_id BIGINT NOT NULL,
  relation_type VARCHAR(50) NOT NULL DEFAULT 'creator',
  CONSTRAINT fk_work_artisans_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_artisans_artisan FOREIGN KEY (artisan_id) REFERENCES artisans(artisan_id),
  UNIQUE KEY uk_work_artisan (work_id, artisan_id, relation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS work_kilns (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  kiln_id BIGINT NOT NULL,
  CONSTRAINT fk_work_kilns_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_work_kilns_kiln FOREIGN KEY (kiln_id) REFERENCES kilns(kiln_id),
  UNIQUE KEY uk_work_kiln (work_id, kiln_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS taxonomy_concepts (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  tax_id BIGINT NOT NULL,
  concept_id BIGINT NOT NULL,
  confidence DECIMAL(5,4) NOT NULL DEFAULT 1.0000,
  CONSTRAINT fk_taxonomy_concepts_tax FOREIGN KEY (tax_id) REFERENCES taxonomy(tax_id) ON DELETE CASCADE,
  CONSTRAINT fk_taxonomy_concepts_concept FOREIGN KEY (concept_id) REFERENCES culture_concepts(concept_id),
  UNIQUE KEY uk_taxonomy_concept (tax_id, concept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS taxonomy_similarity (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  source_tax_id BIGINT NOT NULL,
  target_tax_id BIGINT NOT NULL,
  similarity_reason VARCHAR(255) NOT NULL,
  score DECIMAL(5,4) NOT NULL DEFAULT 1.0000,
  CONSTRAINT fk_taxonomy_similarity_source FOREIGN KEY (source_tax_id) REFERENCES taxonomy(tax_id) ON DELETE CASCADE,
  CONSTRAINT fk_taxonomy_similarity_target FOREIGN KEY (target_tax_id) REFERENCES taxonomy(tax_id) ON DELETE CASCADE,
  UNIQUE KEY uk_taxonomy_similarity (source_tax_id, target_tax_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS operation_logs (
  log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  actor_user_id BIGINT,
  action VARCHAR(80) NOT NULL,
  entity_type VARCHAR(80) NOT NULL,
  entity_id BIGINT,
  details_json JSON,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_operation_logs_actor FOREIGN KEY (actor_user_id) REFERENCES users(user_id),
  INDEX idx_operation_logs_entity (entity_type, entity_id),
  INDEX idx_operation_logs_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS model_retraining_queue (
  queue_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  task_id BIGINT NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  image_path VARCHAR(255) NOT NULL,
  status ENUM('pending', 'exported', 'used', 'ignored') NOT NULL DEFAULT 'pending',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  exported_at DATETIME,
  CONSTRAINT fk_retraining_task FOREIGN KEY (task_id) REFERENCES recognition_tasks(task_id) ON DELETE CASCADE,
  CONSTRAINT fk_retraining_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  INDEX idx_retraining_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品评论表（支持楼中楼）
-- 需求文档 3.1.8
-- ============================================================
CREATE TABLE IF NOT EXISTS work_comments (
  comment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  work_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  parent_id BIGINT DEFAULT NULL,
  content TEXT NOT NULL,
  like_count INT NOT NULL DEFAULT 0,
  status ENUM('visible', 'hidden', 'deleted') NOT NULL DEFAULT 'visible',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_comments_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  CONSTRAINT fk_comments_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_comments_parent FOREIGN KEY (parent_id) REFERENCES work_comments(comment_id) ON DELETE CASCADE,
  INDEX idx_comments_work (work_id, status, created_at),
  INDEX idx_comments_user (user_id, created_at),
  INDEX idx_comments_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品收藏表
-- 需求文档 3.1.9
-- ============================================================
CREATE TABLE IF NOT EXISTS work_favorites (
  favorite_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  work_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_favorites_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_favorites_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  UNIQUE KEY uk_user_work_favorite (user_id, work_id),
  INDEX idx_favorites_work (work_id),
  INDEX idx_favorites_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 作品点赞表
-- 需求文档 3.1.10
-- ============================================================
CREATE TABLE IF NOT EXISTS work_likes (
  like_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  work_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_likes_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_likes_work FOREIGN KEY (work_id) REFERENCES works(work_id) ON DELETE CASCADE,
  UNIQUE KEY uk_user_work_like (user_id, work_id),
  INDEX idx_likes_work (work_id),
  INDEX idx_likes_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
