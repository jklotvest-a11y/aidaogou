USE aidaogou;
SET NAMES utf8mb4;

-- 商品知识库只保留“每个商品一条综合资料”。技术参考资料保留在库中，
-- 但移至独立的技术资料范围，不参与商品知识库列表与后续商品 RAG。
SET @has_library_scope := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='knowledge_document' AND column_name='library_scope');
SET @sql_library_scope := IF(@has_library_scope=0,'ALTER TABLE knowledge_document ADD COLUMN library_scope VARCHAR(32) NOT NULL DEFAULT ''商品知识库'' AFTER source_type','SELECT 1'); PREPARE stmt_library_scope FROM @sql_library_scope; EXECUTE stmt_library_scope; DEALLOCATE PREPARE stmt_library_scope;

UPDATE knowledge_document
SET library_scope='技术资料',
    source_type='系统技术资料',
    knowledge_type='技术资料',
    product_id=NULL,
    product_no=NULL,
    product_name='系统技术资料',
    cover_url=NULL
WHERE file_name IN (
  'vue3-composition-api.md',
  'spring-ai-rag.md',
  'java21-virtual-threads.md',
  'mysql8-index-optimization.md',
  'function-calling-tool-center.md',
  'embedding-similarity-search.md',
  'spring-ai-etl-pipeline.md',
  'knowledge-annotation-policy.md'
);

-- 修复早期导入时受错误字符集影响的 7 条目录字段。源内容与商品目录一致，
-- 用确定的商品编号精确覆盖，避免对正常中文做批量转码。
UPDATE product SET
  specs='A18 Pro · 48MP Pro相机 · 5G',
  description='iPhone 16 Pro，A18 Pro · 48MP Pro相机 · 5G，适合日常使用与品质升级。',
  selling_points='A18 Pro · 48MP Pro相机 · 5G',
  ai_summary='A18 Pro · 48MP Pro相机 · 5G'
WHERE product_no='SP202606260001';
UPDATE product SET
  specs='骁龙8至尊版 · 6500mAh · 120W快充',
  description='真我 GT7 Pro，骁龙8至尊版 · 6500mAh · 120W快充，适合日常使用与品质升级。',
  selling_points='骁龙8至尊版 · 6500mAh · 120W快充',
  ai_summary='骁龙8至尊版 · 6500mAh · 120W快充'
WHERE product_no='SP202606260013';
UPDATE product SET
  specs='可调重量 · 训练记录 · APP指导',
  description='智能哑铃，可调重量 · 训练记录 · APP指导，适合日常使用与品质升级。',
  selling_points='可调重量 · 训练记录 · APP指导',
  ai_summary='可调重量 · 训练记录 · APP指导'
WHERE product_no='SP202606260025';
UPDATE product SET
  specs='M4 Pro · Liquid Retina XDR · 24GB',
  description='MacBook Pro M4 Pro 14，M4 Pro · Liquid Retina XDR · 24GB，适合日常使用与品质升级。',
  selling_points='M4 Pro · Liquid Retina XDR · 24GB',
  ai_summary='M4 Pro · Liquid Retina XDR · 24GB'
WHERE product_no='SP202606260082';
UPDATE product SET
  specs='酷睿i9 · RTX5070 · 16英寸 2.5K',
  description='拯救者 Y9000P，酷睿i9 · RTX5070 · 16英寸 2.5K，适合日常使用与品质升级。',
  selling_points='酷睿i9 · RTX5070 · 16英寸 2.5K',
  ai_summary='酷睿i9 · RTX5070 · 16英寸 2.5K'
WHERE product_no='SP202606260085';
UPDATE product SET
  specs='酷睿Ultra 5 · 2.8K OLED · 16GB',
  description='星Book Pro 14，酷睿Ultra 5 · 2.8K OLED · 16GB，适合日常使用与品质升级。',
  selling_points='酷睿Ultra 5 · 2.8K OLED · 16GB',
  ai_summary='酷睿Ultra 5 · 2.8K OLED · 16GB'
WHERE product_no='SP202606260088';
UPDATE product SET
  specs='1.74英寸 · GPS · 21天续航',
  description='手环 9 Pro，1.74英寸 · GPS · 21天续航，适合日常使用与品质升级。',
  selling_points='1.74英寸 · GPS · 21天续航',
  ai_summary='1.74英寸 · GPS · 21天续航'
WHERE product_no='SP202606260126';

-- 原有每个商品有详情、包装、售后、参数 4 条资料。合并前先清除它们的
-- 切片，避免旧切片继续指向已删除或内容已变更的资料。
DELETE c
FROM knowledge_chunk c
JOIN knowledge_document d ON d.id=c.document_id
WHERE d.library_scope='商品知识库'
  AND d.source_type='商品详情'
  AND d.product_id IS NOT NULL;

UPDATE knowledge_document d
JOIN (
  SELECT product_id, MIN(id) AS keep_id
  FROM knowledge_document
  WHERE library_scope='商品知识库'
    AND source_type='商品详情'
    AND product_id IS NOT NULL
  GROUP BY product_id
) kept ON kept.keep_id=d.id
JOIN product p ON p.id=d.product_id
SET d.product_no=p.product_no,
    d.product_name=p.name,
    d.cover_url=p.cover_url,
    d.title=CONCAT(p.name,' 商品知识'),
    d.knowledge_type='商品综合资料',
    d.source_type='商品详情',
    d.status='启用',
    d.sort_order=p.sort_order * 10,
    d.file_name=CONCAT('product-',p.id,'-knowledge.md'),
    d.source_url=CONCAT('catalog://',p.product_no),
    d.file_url=CONCAT('catalog://',p.product_no),
    d.content=CONCAT(
      '商品名称：',COALESCE(p.name,''),
      '\n商品编号：',COALESCE(p.product_no,''),
      '\n品牌：',COALESCE(p.brand,''),
      '\n商品类别：',COALESCE(p.category,''),
      '\n\n【商品介绍】\n',COALESCE(NULLIF(p.description,''),CONCAT(p.name,'，',COALESCE(p.specs,'核心参数以商品详情页为准'),'，适合日常使用。')),
      '\n\n【核心卖点】\n',COALESCE(NULLIF(p.selling_points,''),p.specs,'以商品详情页为准'),
      '\n\n【规格参数】\n',COALESCE(NULLIF(p.specs,''),'核心参数以商品详情页为准。'),
      '\n\n【包装清单】\n',COALESCE(NULLIF(p.package_info,''),'主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。'),
      '\n\n【售后说明】\n',COALESCE(NULLIF(p.after_sale,''),'支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。'),
      '\n\n【导购摘要】\n',COALESCE(NULLIF(p.ai_summary,''),NULLIF(p.selling_points,''),p.specs,'适合日常使用。'),
      '\n\n【资料状态】\n当前为商城商品目录整理的基础资料，待补充品牌官方或商家提供的真实文件后复核更新。'
    ),
    d.chunk_count=0;

DELETE d
FROM knowledge_document d
JOIN (
  SELECT product_id, MIN(id) AS keep_id
  FROM knowledge_document
  WHERE library_scope='商品知识库'
    AND source_type='商品详情'
    AND product_id IS NOT NULL
  GROUP BY product_id
) kept ON kept.product_id=d.product_id
WHERE d.library_scope='商品知识库'
  AND d.source_type='商品详情'
  AND d.id<>kept.keep_id;
