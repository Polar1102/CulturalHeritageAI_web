-- Trigger for collecting incorrect recognition feedback for later model retraining.

DELIMITER $$

DROP TRIGGER IF EXISTS trg_recognition_wrong_feedback_queue $$

CREATE TRIGGER trg_recognition_wrong_feedback_queue
AFTER INSERT ON recognition_tasks
FOR EACH ROW
BEGIN
  IF NEW.user_feedback = 'wrong' THEN
    INSERT IGNORE INTO model_retraining_queue (
      task_id,
      user_id,
      image_path,
      status,
      created_at
    ) VALUES (
      NEW.task_id,
      NEW.user_id,
      NEW.image_path,
      'pending',
      CURRENT_TIMESTAMP
    );
  END IF;
END $$

-- ============================================================
-- 更新反馈为 wrong 时也自动写入重训练队列（覆盖 UPDATE 场景）
-- ============================================================
DROP TRIGGER IF EXISTS trg_recognition_wrong_feedback_update $$

CREATE TRIGGER trg_recognition_wrong_feedback_update
AFTER UPDATE ON recognition_tasks
FOR EACH ROW
BEGIN
  IF NEW.user_feedback = 'wrong' AND (OLD.user_feedback IS NULL OR OLD.user_feedback <> 'wrong') THEN
    INSERT IGNORE INTO model_retraining_queue (
      task_id,
      user_id,
      image_path,
      status,
      created_at
    ) VALUES (
      NEW.task_id,
      NEW.user_id,
      NEW.image_path,
      'pending',
      CURRENT_TIMESTAMP
    );
  END IF;
END $$

DELIMITER ;

-- ============================================================
-- 点赞时自动更新 works.like_count
-- ============================================================
DELIMITER $$

DROP TRIGGER IF EXISTS trg_work_likes_insert $$

CREATE TRIGGER trg_work_likes_insert
AFTER INSERT ON work_likes
FOR EACH ROW
BEGIN
  UPDATE works SET like_count = like_count + 1 WHERE work_id = NEW.work_id;
END $$

-- ============================================================
-- 取消点赞时自动更新 works.like_count
-- ============================================================
DROP TRIGGER IF EXISTS trg_work_likes_delete $$

CREATE TRIGGER trg_work_likes_delete
AFTER DELETE ON work_likes
FOR EACH ROW
BEGIN
  UPDATE works SET like_count = GREATEST(like_count - 1, 0) WHERE work_id = OLD.work_id;
END $$

DELIMITER ;
