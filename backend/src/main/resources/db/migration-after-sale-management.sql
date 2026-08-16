USE aidaogou;
SET NAMES utf8mb4;

-- Compatibility fields used by the after-sale rule manager. This migration is
-- safe to execute more than once on MySQL 5.7 and MySQL 8.
SET @has_rule_type := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'after_sale_rule' AND column_name = 'rule_type');
SET @sql_rule_type := IF(@has_rule_type = 0, 'ALTER TABLE after_sale_rule ADD COLUMN rule_type VARCHAR(32) NULL AFTER title', 'SELECT 1');
PREPARE stmt_rule_type FROM @sql_rule_type;
EXECUTE stmt_rule_type;
DEALLOCATE PREPARE stmt_rule_type;

SET @has_scenario := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'after_sale_rule' AND column_name = 'scenario');
SET @sql_scenario := IF(@has_scenario = 0, 'ALTER TABLE after_sale_rule ADD COLUMN scenario VARCHAR(500) NULL AFTER category_id', 'SELECT 1');
PREPARE stmt_scenario FROM @sql_scenario;
EXECUTE stmt_scenario;
DEALLOCATE PREPARE stmt_scenario;

SET @has_processing_time := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'after_sale_rule' AND column_name = 'processing_time');
SET @sql_processing_time := IF(@has_processing_time = 0, 'ALTER TABLE after_sale_rule ADD COLUMN processing_time VARCHAR(255) NULL AFTER scenario', 'SELECT 1');
PREPARE stmt_processing_time FROM @sql_processing_time;
EXECUTE stmt_processing_time;
DEALLOCATE PREPARE stmt_processing_time;

SET @has_sort_order := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'after_sale_rule' AND column_name = 'sort_order');
SET @sql_sort_order := IF(@has_sort_order = 0, 'ALTER TABLE after_sale_rule ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER enabled', 'SELECT 1');
PREPARE stmt_sort_order FROM @sql_sort_order;
EXECUTE stmt_sort_order;
DEALLOCATE PREPARE stmt_sort_order;

UPDATE after_sale_rule
SET rule_type = CASE
      WHEN title LIKE '%换货%' THEN '换货'
      WHEN title LIKE '%质保%' OR title LIKE '%维修%' THEN '质保'
      WHEN title LIKE '%退款%' OR title LIKE '%取消%' THEN '退款'
      WHEN title LIKE '%物流%' THEN '物流'
      ELSE '退货'
    END,
    scenario = COALESCE(NULLIF(scenario, ''), content),
    processing_time = COALESCE(NULLIF(processing_time, ''), '客服将在 1-3 个工作日内完成审核并反馈'),
    sort_order = CASE WHEN sort_order = 0 THEN id ELSE sort_order END
WHERE rule_type IS NULL OR rule_type = '' OR scenario IS NULL OR scenario = '' OR processing_time IS NULL OR processing_time = '';

INSERT INTO after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order)
SELECT '七天无理由退货规则','退货',NULL,
       '用户收到商品后对商品不满意，且商品不影响二次销售',
       '1-3 个工作日审核，仓库签收后 1-2 个工作日退款',
       '用户收到商品后对商品不满意，且商品不影响二次销售。',
       '退货,七天无理由',1,1
WHERE NOT EXISTS (SELECT 1 FROM after_sale_rule WHERE title='七天无理由退货规则');

INSERT INTO after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order)
SELECT '数码商品质量问题换货规则','换货',NULL,
       '手机、电脑、耳机等数码商品出现疑似人为质量问题',
       '1-3 个工作日审核，换货商品 3-5 个工作日寄出',
       '手机、电脑、耳机等数码商品出现质量问题时，请先提交检测凭证。',
       '换货,质量问题',1,2
WHERE NOT EXISTS (SELECT 1 FROM after_sale_rule WHERE title='数码商品质量问题换货规则');

INSERT INTO after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order)
SELECT '家电商品保修维修规则','质保',NULL,
       '家电商品在质保期内出现使用故障',
       '客服登记 1 个工作日完成，维修时效以品牌售后为准',
       '家电商品在质保期内出现使用故障时，按品牌保修政策处理。',
       '质保,维修',1,3
WHERE NOT EXISTS (SELECT 1 FROM after_sale_rule WHERE title='家电商品保修维修规则');

INSERT INTO after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order)
SELECT '订单取消退款规则','退款',NULL,
       '已支付但尚未发货的订单需要取消',
       '系统实时处理',
       '已支付但尚未发货的订单可提交取消申请，退款按原支付路径返还。',
       '退款,取消订单',1,4
WHERE NOT EXISTS (SELECT 1 FROM after_sale_rule WHERE title='订单取消退款规则');

INSERT INTO after_sale_rule(title,rule_type,category_id,scenario,processing_time,content,keywords,enabled,sort_order)
SELECT '物流异常处理规则','物流',NULL,
       '商品长时间未更新物流、派送异常或签收异常',
       '1 个工作日内反馈处理结果',
       '物流状态超过 48 小时未更新时可联系客服核查并登记异常。',
       '物流,异常',1,5
WHERE NOT EXISTS (SELECT 1 FROM after_sale_rule WHERE title='物流异常处理规则');
