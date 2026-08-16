USE aidaogou;
SET NAMES utf8mb4;

-- 兼容已有演示库；全新环境请直接使用 schema.sql + data.sql。
-- 该脚本可重复执行（MySQL 5.7 / 8.0）。
SET @has_email := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'email');
SET @sql_email := IF(@has_email = 0, 'ALTER TABLE sys_user ADD COLUMN email VARCHAR(128) NULL AFTER phone', 'SELECT 1');
PREPARE stmt_email FROM @sql_email;
EXECUTE stmt_email;
DEALLOCATE PREPARE stmt_email;

SET @has_deleted := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'deleted');
SET @sql_deleted := IF(@has_deleted = 0, 'ALTER TABLE sys_user ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0 AFTER status', 'SELECT 1');
PREPARE stmt_deleted FROM @sql_deleted;
EXECUTE stmt_deleted;
DEALLOCATE PREPARE stmt_deleted;
