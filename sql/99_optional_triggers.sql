-- ============================================================
-- 99_optional_triggers.sql —— 可选触发器兜底
-- 依据 docs/02-数据库设计与E-R图.md §6.4
-- 需要 CREATE TRIGGER 权限；binlog 开启时须用 root 执行，
-- 否则普通账号会报 ERROR 1419
-- ============================================================

USE hr_system;

DELIMITER //

DROP TRIGGER IF EXISTS trg_employee_locked//
CREATE TRIGGER trg_employee_locked BEFORE UPDATE ON employee FOR EACH ROW
BEGIN
  IF OLD.info_locked = 1 AND (
       NOT (NEW.name <=> OLD.name)             OR NOT (NEW.gender <=> OLD.gender)
    OR NOT (NEW.birth_date <=> OLD.birth_date) OR NOT (NEW.native_place <=> OLD.native_place)
    OR NOT (NEW.education <=> OLD.education)   OR NOT (NEW.school <=> OLD.school)
    OR NOT (NEW.major <=> OLD.major)) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'locked profile fields cannot be changed';
  END IF;
END//

DROP TRIGGER IF EXISTS trg_achievement_guard//
CREATE TRIGGER trg_achievement_guard BEFORE UPDATE ON achievement FOR EACH ROW
BEGIN
  IF NOT (NEW.title <=> OLD.title) OR NOT (NEW.detail <=> OLD.detail)
     OR NEW.emp_no <> OLD.emp_no OR NEW.cycle_id <> OLD.cycle_id
     OR (OLD.status <> 'PENDING' AND NEW.status <> OLD.status) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'achievement content is append-only';
  END IF;
END//

DROP TRIGGER IF EXISTS trg_salary_change_no_update//
CREATE TRIGGER trg_salary_change_no_update BEFORE UPDATE ON salary_change FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'salary_change is append-only';
END//

DROP TRIGGER IF EXISTS trg_salary_change_no_delete//
CREATE TRIGGER trg_salary_change_no_delete BEFORE DELETE ON salary_change FOR EACH ROW
BEGIN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'salary_change is append-only';
END//

DELIMITER ;
