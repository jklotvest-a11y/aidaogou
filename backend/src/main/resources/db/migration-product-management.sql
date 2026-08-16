USE aidaogou;
SET NAMES utf8mb4;

-- 为已有商品表补齐后台商品管理字段；可重复执行（MySQL 5.7 / 8.0）。
SET @has_product_no := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'product_no');
SET @sql_product_no := IF(@has_product_no = 0, 'ALTER TABLE product ADD COLUMN product_no VARCHAR(64) NULL AFTER brand_id', 'SELECT 1');
PREPARE stmt_product_no FROM @sql_product_no;
EXECUTE stmt_product_no;
DEALLOCATE PREPARE stmt_product_no;

SET @has_product_no_index := (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'product' AND index_name = 'uk_product_product_no');
SET @sql_product_no_index := IF(@has_product_no_index = 0, 'ALTER TABLE product ADD UNIQUE KEY uk_product_product_no(product_no)', 'SELECT 1');
PREPARE stmt_product_no_index FROM @sql_product_no_index;
EXECUTE stmt_product_no_index;
DEALLOCATE PREPARE stmt_product_no_index;

SET @has_original_price := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'original_price');
SET @sql_original_price := IF(@has_original_price = 0, 'ALTER TABLE product ADD COLUMN original_price DECIMAL(12,2) NULL AFTER price', 'SELECT 1');
PREPARE stmt_original_price FROM @sql_original_price;
EXECUTE stmt_original_price;
DEALLOCATE PREPARE stmt_original_price;

SET @has_recommend := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'recommend');
SET @sql_recommend := IF(@has_recommend = 0, 'ALTER TABLE product ADD COLUMN recommend TINYINT NOT NULL DEFAULT 0 AFTER rating', 'SELECT 1');
PREPARE stmt_recommend FROM @sql_recommend;
EXECUTE stmt_recommend;
DEALLOCATE PREPARE stmt_recommend;

SET @has_sort_order := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'sort_order');
SET @sql_sort_order := IF(@has_sort_order = 0, 'ALTER TABLE product ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER recommend', 'SELECT 1');
PREPARE stmt_sort_order FROM @sql_sort_order;
EXECUTE stmt_sort_order;
DEALLOCATE PREPARE stmt_sort_order;

SET @has_selling_points := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'selling_points');
SET @sql_selling_points := IF(@has_selling_points = 0, 'ALTER TABLE product ADD COLUMN selling_points VARCHAR(500) NULL AFTER description', 'SELECT 1');
PREPARE stmt_selling_points FROM @sql_selling_points;
EXECUTE stmt_selling_points;
DEALLOCATE PREPARE stmt_selling_points;

SET @has_tags := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'tags');
SET @sql_tags := IF(@has_tags = 0, 'ALTER TABLE product ADD COLUMN tags VARCHAR(500) NULL AFTER selling_points', 'SELECT 1');
PREPARE stmt_tags FROM @sql_tags;
EXECUTE stmt_tags;
DEALLOCATE PREPARE stmt_tags;

SET @has_package_info := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'package_info');
SET @sql_package_info := IF(@has_package_info = 0, 'ALTER TABLE product ADD COLUMN package_info TEXT NULL AFTER description', 'SELECT 1');
PREPARE stmt_package_info FROM @sql_package_info;
EXECUTE stmt_package_info;
DEALLOCATE PREPARE stmt_package_info;

SET @has_after_sale := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'after_sale');
SET @sql_after_sale := IF(@has_after_sale = 0, 'ALTER TABLE product ADD COLUMN after_sale TEXT NULL AFTER package_info', 'SELECT 1');
PREPARE stmt_after_sale FROM @sql_after_sale;
EXECUTE stmt_after_sale;
DEALLOCATE PREPARE stmt_after_sale;

SET @has_ai_summary := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'product' AND column_name = 'ai_summary');
SET @sql_ai_summary := IF(@has_ai_summary = 0, 'ALTER TABLE product ADD COLUMN ai_summary TEXT NULL AFTER after_sale', 'SELECT 1');
PREPARE stmt_ai_summary FROM @sql_ai_summary;
EXECUTE stmt_ai_summary;
DEALLOCATE PREPARE stmt_ai_summary;

-- 商品相册表用于保存新增/编辑商品的多张图片；旧库没有该表时自动创建。
CREATE TABLE IF NOT EXISTS product_image (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  url VARCHAR(500) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  INDEX idx_image_product(product_id)
);

CREATE TABLE IF NOT EXISTS product_param (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  group_name VARCHAR(64) NOT NULL,
  param_name VARCHAR(128) NOT NULL,
  param_value VARCHAR(1000) NOT NULL,
  is_core TINYINT NOT NULL DEFAULT 0,
  sort_order INT NOT NULL DEFAULT 0,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_param_product(product_id,sort_order)
);

UPDATE product SET product_no = CONCAT('SP20260626', LPAD(id, 4, '0')) WHERE product_no IS NULL OR product_no = '';
UPDATE product SET original_price = ROUND(price * 1.12, 2) WHERE original_price IS NULL;
UPDATE product SET recommend = IF(rating >= 4.7, 1, 0) WHERE recommend = 0;
UPDATE product SET sort_order = id WHERE sort_order = 0;
