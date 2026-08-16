USE aidaogou;
SET NAMES utf8mb4;

-- 扩展 AI 模型配置列表字段；脚本可重复执行（MySQL 5.7 / 8.0）。
SET @has_temperature := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'ai_model_config' AND column_name = 'temperature');
SET @sql_temperature := IF(@has_temperature = 0, 'ALTER TABLE ai_model_config ADD COLUMN temperature DECIMAL(4,2) NULL AFTER model_type', 'SELECT 1');
PREPARE stmt_temperature FROM @sql_temperature;
EXECUTE stmt_temperature;
DEALLOCATE PREPARE stmt_temperature;

SET @has_max_output_tokens := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'ai_model_config' AND column_name = 'max_output_tokens');
SET @sql_max_output_tokens := IF(@has_max_output_tokens = 0, 'ALTER TABLE ai_model_config ADD COLUMN max_output_tokens INT NULL AFTER temperature', 'SELECT 1');
PREPARE stmt_max_output_tokens FROM @sql_max_output_tokens;
EXECUTE stmt_max_output_tokens;
DEALLOCATE PREPARE stmt_max_output_tokens;

SET @has_usage_description := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'ai_model_config' AND column_name = 'usage_description');
SET @sql_usage_description := IF(@has_usage_description = 0, 'ALTER TABLE ai_model_config ADD COLUMN usage_description VARCHAR(500) NULL AFTER max_output_tokens', 'SELECT 1');
PREPARE stmt_usage_description FROM @sql_usage_description;
EXECUTE stmt_usage_description;
DEALLOCATE PREPARE stmt_usage_description;

SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'ai_model_config' AND column_name = 'updated_at');
SET @sql_updated_at := IF(@has_updated_at = 0, 'ALTER TABLE ai_model_config ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at', 'SELECT 1');
PREPARE stmt_updated_at FROM @sql_updated_at;
EXECUTE stmt_updated_at;
DEALLOCATE PREPARE stmt_updated_at;

UPDATE ai_model_config
SET temperature = CASE WHEN model_type = 'CHAT' THEN COALESCE(temperature, 0.70) ELSE NULL END,
    max_output_tokens = CASE WHEN model_type = 'CHAT' THEN COALESCE(max_output_tokens, 2048) ELSE NULL END,
    usage_description = CASE
      WHEN model_type = 'EMBEDDING' THEN COALESCE(NULLIF(usage_description, ''), '向量模型：商品知识切片、参数和 FAQ 检索')
      ELSE COALESCE(NULLIF(usage_description, ''), '对话模型：智能导购、商品问答与 Agent 工具调用')
    END;
