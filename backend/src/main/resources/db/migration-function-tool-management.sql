USE aidaogou;
SET NAMES utf8mb4;

-- 扩展 Function Tool 管理字段；脚本可重复执行（MySQL 5.7 / 8.0）。
SET @has_tool_type := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'tool_type');
SET @sql_tool_type := IF(@has_tool_type = 0, 'ALTER TABLE function_tool ADD COLUMN tool_type VARCHAR(32) NOT NULL DEFAULT ''商品'' AFTER name', 'SELECT 1');
PREPARE stmt_tool_type FROM @sql_tool_type;
EXECUTE stmt_tool_type;
DEALLOCATE PREPARE stmt_tool_type;

SET @has_call_method := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'call_method');
SET @sql_call_method := IF(@has_call_method = 0, 'ALTER TABLE function_tool ADD COLUMN call_method VARCHAR(32) NOT NULL DEFAULT ''SERVICE'' AFTER tool_type', 'SELECT 1');
PREPARE stmt_call_method FROM @sql_call_method;
EXECUTE stmt_call_method;
DEALLOCATE PREPARE stmt_call_method;

SET @has_service_bean := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'service_bean');
SET @sql_service_bean := IF(@has_service_bean = 0, 'ALTER TABLE function_tool ADD COLUMN service_bean VARCHAR(128) NULL AFTER call_method', 'SELECT 1');
PREPARE stmt_service_bean FROM @sql_service_bean;
EXECUTE stmt_service_bean;
DEALLOCATE PREPARE stmt_service_bean;

SET @has_method_name := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'method_name');
SET @sql_method_name := IF(@has_method_name = 0, 'ALTER TABLE function_tool ADD COLUMN method_name VARCHAR(128) NULL AFTER service_bean', 'SELECT 1');
PREPARE stmt_method_name FROM @sql_method_name;
EXECUTE stmt_method_name;
DEALLOCATE PREPARE stmt_method_name;

SET @has_result_schema := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'result_schema');
SET @sql_result_schema := IF(@has_result_schema = 0, 'ALTER TABLE function_tool ADD COLUMN result_schema JSON NULL AFTER parameters_schema', 'SELECT 1');
PREPARE stmt_result_schema FROM @sql_result_schema;
EXECUTE stmt_result_schema;
DEALLOCATE PREPARE stmt_result_schema;

SET @has_sort_order := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'sort_order');
SET @sql_sort_order := IF(@has_sort_order = 0, 'ALTER TABLE function_tool ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER enabled', 'SELECT 1');
PREPARE stmt_sort_order FROM @sql_sort_order;
EXECUTE stmt_sort_order;
DEALLOCATE PREPARE stmt_sort_order;

SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'function_tool' AND column_name = 'updated_at');
SET @sql_updated_at := IF(@has_updated_at = 0, 'ALTER TABLE function_tool ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER sort_order', 'SELECT 1');
PREPARE stmt_updated_at FROM @sql_updated_at;
EXECUTE stmt_updated_at;
DEALLOCATE PREPARE stmt_updated_at;

-- 兼容基础 data.sql 中的旧工具编码，避免迁移后出现两套重复工具。
DELETE FROM function_tool WHERE code IN ('search_products','get_realtime_product','get_order_status','submit_recommendation');

INSERT INTO function_tool(code,name,tool_type,call_method,service_bean,method_name,description,parameters_schema,result_schema,enabled,sort_order)
VALUES
('PRODUCT_SELECT_BY_ID','商品详情查询工具','商品查询','SPRING_SERVICE','shopService','product','按商品 ID 查询当前商品基础信息；价格、库存与规格以返回数据为准。','{"type":"object","properties":{"productId":{"type":"integer","description":"商品 ID"}},"required":["productId"]}','{"type":"object","properties":{"id":{"type":"integer"},"name":{"type":"string"},"brand":{"type":"string"},"category":{"type":"string"},"price":{"type":"number"},"stock":{"type":"integer"},"rating":{"type":"number"},"specs":{"type":"string"}},"required":["id","name","price","stock"]}',1,1),
('PRODUCT_LIST_QUERY','商品候选检索工具','商品检索','SPRING_SERVICE','shopService','products','按关键词、标准分类和品牌检索在售商品候选集；预算筛选由调用方基于返回价格执行。','{"type":"object","properties":{"keyword":{"type":"string"},"category":{"type":"string"},"brand":{"type":"string"},"budgetMax":{"type":"number","description":"调用方用于结果过滤的预算上限"}}}','{"type":"object","properties":{"items":{"type":"array","items":{"type":"object"}}},"required":["items"]}',1,2),
('PRODUCT_PRICE_QUERY','商品价格核验工具','商品核验','SPRING_SERVICE','shopService','product','根据商品 ID 读取当前售价与原价；不得使用模型生成的价格替代查询结果。','{"type":"object","properties":{"productId":{"type":"integer","description":"商品 ID"}},"required":["productId"]}','{"type":"object","properties":{"productId":{"type":"integer"},"price":{"type":"number"},"originalPrice":{"type":"number"}},"required":["price"]}',1,3),
('PRODUCT_STOCK_QUERY','商品库存核验工具','商品核验','SPRING_SERVICE','shopService','product','根据商品 ID 核验当前库存和在售状态；库存不足时不得推荐购买。','{"type":"object","properties":{"productId":{"type":"integer","description":"商品 ID"}},"required":["productId"]}','{"type":"object","properties":{"productId":{"type":"integer"},"stock":{"type":"integer"},"status":{"type":"string"}},"required":["stock"]}',1,4),
('USER_PROFILE_QUERY','当前用户资料查询工具','用户','SPRING_SERVICE','shopService','profile','只读取当前已登录用户的基础资料；不接受任意用户 ID，避免跨用户读取。','{"type":"object","properties":{}}','{"type":"object","properties":{"id":{"type":"integer"},"nickname":{"type":"string"},"phone":{"type":"string"}},"required":["id"]}',1,5),
('ORDER_STATUS_QUERY','当前用户订单查询工具','订单','SPRING_SERVICE','shopService','orders','只查询当前已登录用户的订单；调用方可在返回列表中按订单号匹配状态。','{"type":"object","properties":{"orderNo":{"type":"string","description":"可选，用于在当前用户订单中筛选"}}}','{"type":"object","properties":{"items":{"type":"array","items":{"type":"object"}}},"required":["items"]}',1,6),
('PRODUCT_KNOWLEDGE_SEARCH','商品知识检索工具','知识检索','SPRING_SERVICE','knowledgeDocumentService','search','依赖真实切片与 Embedding 向量；当前知识库尚未建立真实向量，因此保持停用。','{"type":"object","properties":{"question":{"type":"string"},"productId":{"type":"integer"},"topK":{"type":"integer","minimum":1,"maximum":10}},"required":["question"]}','{"type":"object","properties":{"chunks":{"type":"array","items":{"type":"object"}}},"required":["chunks"]}',0,7),
('PRODUCT_PROMOTION_QUERY','商品优惠查询工具','商品核验','PENDING','promotionDataSource','queryPromotion','优惠活动数据源尚未接入；停用后不允许 Agent 将演示优惠当作真实优惠。','{"type":"object","properties":{"productId":{"type":"integer"}},"required":["productId"]}','{"type":"object","properties":{"promotion":{"type":"string"},"discount":{"type":"number"}}}',0,8),
('SIMILAR_PRODUCT_QUERY','相似商品查询工具','商品检索','PENDING','similarProductService','search','相似度召回服务尚未接入；停用后不返回演示相似度或虚构商品。','{"type":"object","properties":{"productId":{"type":"integer"},"limit":{"type":"integer","minimum":1,"maximum":10}},"required":["productId"]}','{"type":"object","properties":{"items":{"type":"array","items":{"type":"object"}}}}',0,9)
ON DUPLICATE KEY UPDATE name=VALUES(name),tool_type=VALUES(tool_type),call_method=VALUES(call_method),service_bean=VALUES(service_bean),method_name=VALUES(method_name),description=VALUES(description),parameters_schema=VALUES(parameters_schema),result_schema=VALUES(result_schema),enabled=VALUES(enabled),sort_order=VALUES(sort_order);
