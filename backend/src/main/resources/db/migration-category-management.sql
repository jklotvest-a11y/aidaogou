USE aidaogou;
SET NAMES utf8mb4;

-- 为已有数据库补齐商品分类页面需要的字段；可重复执行（MySQL 5.7 / 8.0）。
SET @has_icon := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'category' AND column_name = 'icon');
SET @sql_icon := IF(@has_icon = 0, 'ALTER TABLE category ADD COLUMN icon VARCHAR(64) NOT NULL DEFAULT ''▦'' AFTER parent_id', 'SELECT 1');
PREPARE stmt_icon FROM @sql_icon;
EXECUTE stmt_icon;
DEALLOCATE PREPARE stmt_icon;

SET @has_description := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'category' AND column_name = 'description');
SET @sql_description := IF(@has_description = 0, 'ALTER TABLE category ADD COLUMN description VARCHAR(500) NULL AFTER status', 'SELECT 1');
PREPARE stmt_description FROM @sql_description;
EXECUTE stmt_description;
DEALLOCATE PREPARE stmt_description;

SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'category' AND column_name = 'updated_at');
SET @sql_updated_at := IF(@has_updated_at = 0, 'ALTER TABLE category ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER description', 'SELECT 1');
PREPARE stmt_updated_at FROM @sql_updated_at;
EXECUTE stmt_updated_at;
DEALLOCATE PREPARE stmt_updated_at;

-- 兼容旧演示数据的分类命名。
UPDATE category SET name='笔记本电脑' WHERE name='笔记本';
UPDATE category SET name='手机通讯' WHERE name='手机';
UPDATE category SET name='耳机音箱' WHERE name='耳机';
