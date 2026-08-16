USE aidaogou;
SET NAMES utf8mb4;

-- 为已有数据库补齐品牌管理页面需要的字段；可重复执行（MySQL 5.7 / 8.0）。
SET @has_official_url := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'brand' AND column_name = 'official_url');
SET @sql_official_url := IF(@has_official_url = 0, 'ALTER TABLE brand ADD COLUMN official_url VARCHAR(500) NULL AFTER logo_url', 'SELECT 1');
PREPARE stmt_official_url FROM @sql_official_url;
EXECUTE stmt_official_url;
DEALLOCATE PREPARE stmt_official_url;

SET @has_sort_order := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'brand' AND column_name = 'sort_order');
SET @sql_sort_order := IF(@has_sort_order = 0, 'ALTER TABLE brand ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER official_url', 'SELECT 1');
PREPARE stmt_sort_order FROM @sql_sort_order;
EXECUTE stmt_sort_order;
DEALLOCATE PREPARE stmt_sort_order;

SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'brand' AND column_name = 'updated_at');
SET @sql_updated_at := IF(@has_updated_at = 0, 'ALTER TABLE brand ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER description', 'SELECT 1');
PREPARE stmt_updated_at FROM @sql_updated_at;
EXECUTE stmt_updated_at;
DEALLOCATE PREPARE stmt_updated_at;
