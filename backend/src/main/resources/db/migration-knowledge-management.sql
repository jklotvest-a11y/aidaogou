USE aidaogou;
SET NAMES utf8mb4;

-- RAG 管理字段；脚本可重复执行，兼容 MySQL 5.7 / 8.0。
SET @has_product_id := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='product_id');
SET @sql_product_id := IF(@has_product_id=0,'ALTER TABLE knowledge_document ADD COLUMN product_id BIGINT NULL AFTER id','SELECT 1'); PREPARE stmt_product_id FROM @sql_product_id; EXECUTE stmt_product_id; DEALLOCATE PREPARE stmt_product_id;
SET @has_product_no := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='product_no');
SET @sql_product_no := IF(@has_product_no=0,'ALTER TABLE knowledge_document ADD COLUMN product_no VARCHAR(64) NULL AFTER product_id','SELECT 1'); PREPARE stmt_product_no FROM @sql_product_no; EXECUTE stmt_product_no; DEALLOCATE PREPARE stmt_product_no;
SET @has_product_name := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='product_name');
SET @sql_product_name := IF(@has_product_name=0,'ALTER TABLE knowledge_document ADD COLUMN product_name VARCHAR(128) NOT NULL DEFAULT ''未关联商品'' AFTER product_no','SELECT 1'); PREPARE stmt_product_name FROM @sql_product_name; EXECUTE stmt_product_name; DEALLOCATE PREPARE stmt_product_name;
SET @has_cover_url := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='cover_url');
SET @sql_cover_url := IF(@has_cover_url=0,'ALTER TABLE knowledge_document ADD COLUMN cover_url VARCHAR(500) NULL AFTER product_name','SELECT 1'); PREPARE stmt_cover_url FROM @sql_cover_url; EXECUTE stmt_cover_url; DEALLOCATE PREPARE stmt_cover_url;
SET @has_knowledge_type := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='knowledge_type');
SET @sql_knowledge_type := IF(@has_knowledge_type=0,'ALTER TABLE knowledge_document ADD COLUMN knowledge_type VARCHAR(32) NOT NULL DEFAULT ''卖点说明'' AFTER title','SELECT 1'); PREPARE stmt_knowledge_type FROM @sql_knowledge_type; EXECUTE stmt_knowledge_type; DEALLOCATE PREPARE stmt_knowledge_type;
SET @has_sort_order := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='sort_order');
SET @sql_sort_order := IF(@has_sort_order=0,'ALTER TABLE knowledge_document ADD COLUMN sort_order INT NOT NULL DEFAULT 0 AFTER status','SELECT 1'); PREPARE stmt_sort_order FROM @sql_sort_order; EXECUTE stmt_sort_order; DEALLOCATE PREPARE stmt_sort_order;
SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='updated_at');
SET @sql_updated_at := IF(@has_updated_at=0,'ALTER TABLE knowledge_document ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at','SELECT 1'); PREPARE stmt_updated_at FROM @sql_updated_at; EXECUTE stmt_updated_at; DEALLOCATE PREPARE stmt_updated_at;
SET @has_file_name := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='file_name');
SET @sql_file_name := IF(@has_file_name=0,'ALTER TABLE knowledge_document ADD COLUMN file_name VARCHAR(255) NULL AFTER file_url','SELECT 1'); PREPARE stmt_file_name FROM @sql_file_name; EXECUTE stmt_file_name; DEALLOCATE PREPARE stmt_file_name;
SET @has_source_url := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='source_url');
SET @sql_source_url := IF(@has_source_url=0,'ALTER TABLE knowledge_document ADD COLUMN source_url VARCHAR(500) NULL AFTER file_name','SELECT 1'); PREPARE stmt_source_url FROM @sql_source_url; EXECUTE stmt_source_url; DEALLOCATE PREPARE stmt_source_url;

SET @has_chunk_title := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='chunk_title');
SET @sql_chunk_title := IF(@has_chunk_title=0,'ALTER TABLE knowledge_chunk ADD COLUMN chunk_title VARCHAR(255) NULL AFTER chunk_no','SELECT 1'); PREPARE stmt_chunk_title FROM @sql_chunk_title; EXECUTE stmt_chunk_title; DEALLOCATE PREPARE stmt_chunk_title;
SET @has_token_count := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='token_count');
SET @sql_token_count := IF(@has_token_count=0,'ALTER TABLE knowledge_chunk ADD COLUMN token_count INT NOT NULL DEFAULT 0 AFTER content','SELECT 1'); PREPARE stmt_token_count FROM @sql_token_count; EXECUTE stmt_token_count; DEALLOCATE PREPARE stmt_token_count;
SET @has_embedding_model := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='embedding_model');
SET @sql_embedding_model := IF(@has_embedding_model=0,'ALTER TABLE knowledge_chunk ADD COLUMN embedding_model VARCHAR(128) NULL AFTER vector_id','SELECT 1'); PREPARE stmt_embedding_model FROM @sql_embedding_model; EXECUTE stmt_embedding_model; DEALLOCATE PREPARE stmt_embedding_model;
SET @has_vector_status := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='vector_status');
SET @sql_vector_status := IF(@has_vector_status=0,'ALTER TABLE knowledge_chunk ADD COLUMN vector_status VARCHAR(32) NOT NULL DEFAULT ''待生成'' AFTER embedding_model','SELECT 1'); PREPARE stmt_vector_status FROM @sql_vector_status; EXECUTE stmt_vector_status; DEALLOCATE PREPARE stmt_vector_status;
SET @has_chunk_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_chunk' AND column_name='updated_at');
SET @sql_chunk_updated_at := IF(@has_chunk_updated_at=0,'ALTER TABLE knowledge_chunk ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER metadata_json','SELECT 1'); PREPARE stmt_chunk_updated_at FROM @sql_chunk_updated_at; EXECUTE stmt_chunk_updated_at; DEALLOCATE PREPARE stmt_chunk_updated_at;

INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 21,'SP202606260020','Vue 3 前端开发实战指南','Vue 3 Composition API 与 script setup 开发要点','卖点说明','用户上传','启用',1,'vue3-composition-api.md','https://vuejs.org/guide/extras/composition-api-faq','https://vuejs.org/guide/extras/composition-api-faq','Vue 3 的 Composition API 由响应式 API、生命周期钩子和依赖注入等能力组成，适合在大型组件中复用状态逻辑。单文件组件推荐使用 script setup，可减少样板代码并获得更直接的类型推断。将页面逻辑拆分为 composable 函数，有利于测试、复用和维护。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='Vue 3 Composition API 与 script setup 开发要点');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 22,'SP202606260019','Spring AI RAG 应用实战指南','Spring AI Retrieval Augmented Generation 实现路径','卖点说明','用户上传','启用',2,'spring-ai-rag.md','https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/retrieval-augmented-generation.html','https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/retrieval-augmented-generation.html','RAG 先把原始资料加载到向量库，再将用户问题转换为查询向量，检索相似资料并把上下文附加到提示词中。Spring AI 提供 QuestionAnswerAdvisor 与 RetrievalAugmentationAdvisor，可组合查询转换、文档检索和生成模块。生产环境应记录来源、相似度、模型版本和检索耗时，确保回答可追溯。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='Spring AI Retrieval Augmented Generation 实现路径');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 23,'SP202606260018','Java 21 编程与并发实战','Java 21 虚拟线程：适用场景与注意事项','卖点说明','用户上传','启用',3,'java21-virtual-threads.md','https://dev.java/learn/new-features/virtual-threads/','https://dev.java/learn/new-features/virtual-threads/','虚拟线程在 Java 21 中正式可用，适合大量并发且主要等待网络或数据库 I/O 的任务。Executors.newVirtualThreadPerTaskExecutor() 可以为每个任务创建虚拟线程。虚拟线程不适合 CPU 密集型计算，也不应通过线程池复用；应针对数据库连接、外部服务调用等有限资源设置限流。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='Java 21 虚拟线程：适用场景与注意事项');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 24,'SP202606260017','MySQL 8 数据库优化指南','MySQL 8 索引设计与执行计划检查清单','参数资料','用户上传','启用',4,'mysql8-index-optimization.md','https://dev.mysql.com/doc/refman/8.0/en/mysql-indexes.html','https://dev.mysql.com/doc/refman/8.0/en/mysql-indexes.html','索引可以减少 WHERE 条件的扫描范围，也可用于连接、排序和分组。联合索引遵循最左前缀原则，索引并非越多越好，因为它会增加存储和写入维护成本。优化查询前应使用 EXPLAIN 检查执行计划，并结合实际选择性、数据规模和慢查询日志验证效果。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='MySQL 8 索引设计与执行计划检查清单');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 25,'SP202606260016','AI Function Calling 工具中心设计','Function Calling 工具注册、校验与审计规范','卖点说明','用户上传','启用',5,'function-calling-tool-center.md','https://docs.spring.io/spring-ai/reference/api/tools.html','https://docs.spring.io/spring-ai/reference/api/tools.html','工具中心把价格、库存、订单和售后规则等确定性数据封装成可调用函数。每个工具需要稳定的编码、入参 Schema、出参 Schema 和权限边界。调用日志应保存运行编号、工具编码、入参、出参、状态和耗时；模型提交的商品推荐必须由后端重新查询价格和库存后再落库。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='Function Calling 工具注册、校验与审计规范');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 26,'SP202606260015','Embedding 向量检索入门','文本 Embedding、余弦相似度与 TopK 检索','参数资料','用户上传','启用',6,'embedding-similarity-search.md','https://docs.spring.io/spring-ai/reference/api/vectordbs.html','https://docs.spring.io/spring-ai/reference/api/vectordbs.html','Embedding 将文本映射为固定维度的向量，向量库通过相似度搜索返回语义相近的文档。知识切片应保留标题、来源、产品编号和权限等元数据，检索时使用 TopK 与相似度阈值控制上下文长度。相似度结果需要展示来源和置信信息，便于运营人员复核。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='文本 Embedding、余弦相似度与 TopK 检索');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 27,'SP202606260014','Spring AI ETL 文档处理手册','原始文档到向量库的 ETL 流程','卖点说明','商品详情','启用',7,'spring-ai-etl-pipeline.md','https://docs.spring.io/spring-ai/reference/api/etl-pipeline.html','https://docs.spring.io/spring-ai/reference/api/etl-pipeline.html','文档入库可拆为读取、转换、切分和写入四个阶段。Markdown、TXT、PDF 和 DOCX 先转成统一的文本文档，再按语义边界切片，避免把表格、代码块和段落从中间截断。每次重建索引需要记录批次号、切片数量、Embedding 模型和失败原因。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='原始文档到向量库的 ETL 流程');
INSERT INTO knowledge_document(product_id,product_no,product_name,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT 28,'SP202606260013','AI 导购知识标注规范','商品知识库资料标注与版本管理规范','售后规则','用户上传','启用',8,'knowledge-annotation-policy.md','https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/concepts.html','https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/concepts.html','知识资料至少标注产品、知识类型、来源、版本、发布时间和有效期。价格、库存和订单状态不写入静态知识片段，而是交给实时工具查询。售后内容要与规则表保持一致；资料下线时同步停用切片并保留审计记录。'
WHERE NOT EXISTS (SELECT 1 FROM knowledge_document WHERE title='商品知识库资料标注与版本管理规范');

-- 将商城现有 140 条目录商品的详情资料批量写入 RAG 原始知识库。
-- 每个商品生成商品详情、包装清单、售后说明、规格参数 4 条资料，共 560 条；按商品与标题幂等，可安全重复执行。
INSERT INTO knowledge_document(product_id,product_no,product_name,cover_url,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT p.id,p.product_no,p.name,p.cover_url,CONCAT(p.name,' 商品详情'),'卖点说明','商品详情','启用',p.sort_order * 10,
       CONCAT('product-',p.id,'-detail.md'),CONCAT('catalog://',p.product_no),CONCAT('catalog://',p.product_no),
       CONCAT('商品编号：',COALESCE(p.product_no,''),'\n商品名称：',COALESCE(p.name,''),'\n品牌：',COALESCE(p.brand,''),'\n商品类别：',COALESCE(p.category,''),'\n商品介绍：',COALESCE(NULLIF(p.description,''),CONCAT(p.name,'，',COALESCE(p.specs,'核心参数以商品详情页为准'),'，适合日常使用。')),'\n核心卖点：',COALESCE(NULLIF(p.selling_points,''),p.specs,'以商品详情页为准'),'\nAI 摘要：',COALESCE(NULLIF(p.ai_summary,''),NULLIF(p.selling_points,''),p.specs,'适合日常使用。'),'\n来源说明：商城商品目录（京东/拼多多公开检索参考，具体 SKU、卖家、价格与库存需人工复核）。')
FROM product p
WHERE p.product_no LIKE 'SP20260626%'
  AND NOT EXISTS (SELECT 1 FROM knowledge_document d WHERE d.product_id=p.id AND d.title=CONCAT(p.name,' 商品详情'));

INSERT INTO knowledge_document(product_id,product_no,product_name,cover_url,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT p.id,p.product_no,p.name,p.cover_url,CONCAT(p.name,' 包装清单'),'FAQ','商品详情','启用',p.sort_order * 10 + 1,
       CONCAT('product-',p.id,'-package.md'),CONCAT('catalog://',p.product_no),CONCAT('catalog://',p.product_no),
       CONCAT('商品：',COALESCE(p.name,''),'\n包装清单：',COALESCE(NULLIF(p.package_info,''),'主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。'),'\n说明：包装清单以实际 SKU 和订单发货为准，详情页资料仅作导购问答参考。')
FROM product p
WHERE p.product_no LIKE 'SP20260626%'
  AND NOT EXISTS (SELECT 1 FROM knowledge_document d WHERE d.product_id=p.id AND d.title=CONCAT(p.name,' 包装清单'));

INSERT INTO knowledge_document(product_id,product_no,product_name,cover_url,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT p.id,p.product_no,p.name,p.cover_url,CONCAT(p.name,' 售后说明'),'售后规则','商品详情','启用',p.sort_order * 10 + 2,
       CONCAT('product-',p.id,'-after-sale.md'),CONCAT('catalog://',p.product_no),CONCAT('catalog://',p.product_no),
       CONCAT('商品：',COALESCE(p.name,''),'\n售后说明：',COALESCE(NULLIF(p.after_sale,''),'支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。'),'\n规则提示：售后时效、退换条件和保修范围以平台售后规则及品牌官方政策为准。')
FROM product p
WHERE p.product_no LIKE 'SP20260626%'
  AND NOT EXISTS (SELECT 1 FROM knowledge_document d WHERE d.product_id=p.id AND d.title=CONCAT(p.name,' 售后说明'));

INSERT INTO knowledge_document(product_id,product_no,product_name,cover_url,title,knowledge_type,source_type,status,sort_order,file_name,source_url,file_url,content)
SELECT p.id,p.product_no,p.name,p.cover_url,CONCAT(p.name,' 规格参数'),'参数资料','商品详情','启用',p.sort_order * 10 + 3,
       CONCAT('product-',p.id,'-specs.md'),CONCAT('catalog://',p.product_no),CONCAT('catalog://',p.product_no),
       CONCAT('商品：',COALESCE(p.name,''),'\n规格参数：',COALESCE(NULLIF(p.specs,''),'核心参数以商品详情页为准。'),'\n分类：',COALESCE(p.category,''),'\n适用场景：适合',COALESCE(p.category,'日常'),'场景；购买前请结合真实 SKU、尺寸、版本和兼容性再次确认。')
FROM product p
WHERE p.product_no LIKE 'SP20260626%'
  AND NOT EXISTS (SELECT 1 FROM knowledge_document d WHERE d.product_id=p.id AND d.title=CONCAT(p.name,' 规格参数'));

-- 不再自动写入 demo-* 切片或伪向量。管理员确认原始资料后，通过管理端
-- “生成切片”和真实 Embedding 服务建立可追溯的检索索引。
