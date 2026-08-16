USE aidaogou;
SET NAMES utf8mb4;

-- 扩展 Prompt 模板字段；脚本可重复执行（MySQL 5.7 / 8.0）。
SET @has_business_type := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'business_type');
SET @sql_business_type := IF(@has_business_type = 0, 'ALTER TABLE prompt_template ADD COLUMN business_type VARCHAR(32) NOT NULL DEFAULT ''GUIDE'' AFTER name', 'SELECT 1');
PREPARE stmt_business_type FROM @sql_business_type;
EXECUTE stmt_business_type;
DEALLOCATE PREPARE stmt_business_type;

SET @has_system_prompt := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'system_prompt');
SET @sql_system_prompt := IF(@has_system_prompt = 0, 'ALTER TABLE prompt_template ADD COLUMN system_prompt TEXT NULL AFTER content', 'SELECT 1');
PREPARE stmt_system_prompt FROM @sql_system_prompt;
EXECUTE stmt_system_prompt;
DEALLOCATE PREPARE stmt_system_prompt;

SET @has_user_prompt := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'user_prompt');
SET @sql_user_prompt := IF(@has_user_prompt = 0, 'ALTER TABLE prompt_template ADD COLUMN user_prompt TEXT NULL AFTER system_prompt', 'SELECT 1');
PREPARE stmt_user_prompt FROM @sql_user_prompt;
EXECUTE stmt_user_prompt;
DEALLOCATE PREPARE stmt_user_prompt;

SET @has_output_format := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'output_format');
SET @sql_output_format := IF(@has_output_format = 0, 'ALTER TABLE prompt_template ADD COLUMN output_format TEXT NULL AFTER user_prompt', 'SELECT 1');
PREPARE stmt_output_format FROM @sql_output_format;
EXECUTE stmt_output_format;
DEALLOCATE PREPARE stmt_output_format;

SET @has_usage_description := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'usage_description');
SET @sql_usage_description := IF(@has_usage_description = 0, 'ALTER TABLE prompt_template ADD COLUMN usage_description VARCHAR(500) NULL AFTER output_format', 'SELECT 1');
PREPARE stmt_usage_description FROM @sql_usage_description;
EXECUTE stmt_usage_description;
DEALLOCATE PREPARE stmt_usage_description;

SET @has_updated_at := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'prompt_template' AND column_name = 'updated_at');
SET @sql_updated_at := IF(@has_updated_at = 0, 'ALTER TABLE prompt_template ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER enabled', 'SELECT 1');
PREPARE stmt_updated_at FROM @sql_updated_at;
EXECUTE stmt_updated_at;
DEALLOCATE PREPARE stmt_updated_at;

INSERT INTO prompt_template(code,name,business_type,content,system_prompt,user_prompt,output_format,usage_description,version,enabled)
VALUES
('OPERATION_GROWTH_REPORT','运营增长报告','OPERATE','你是电商运营分析模块。只根据输入的指标与商品数据分析问题、机会和行动方案；不得补造销售额、转化率、评价量或趋势。数据不足时必须标记为“数据不足”；结论需区分事实、推断和建议；建议必须可执行，并标注优先级、预期影响和验证指标。只返回合法 JSON，不输出 Markdown。','你是电商运营分析模块。只根据输入的指标与商品数据分析问题、机会和行动方案；不得补造销售额、转化率、评价量或趋势。数据不足时必须标记为“数据不足”；结论需区分事实、推断和建议；建议必须可执行，并标注优先级、预期影响和验证指标。只返回合法 JSON，不输出 Markdown。','运营指标：{metrics}\n商品数据：{products}\n\n请输出经营概览、数据事实、风险、机会和按优先级排序的增长动作。','{"executiveSummary":"","facts":[],"risks":[],"opportunities":[],"actions":[{"priority":"P0/P1/P2","action":"","expectedImpact":"","metricToValidate":""}],"dataSufficiency":"充足/不足"}','用于运营增长报告生成，输出应可追溯到输入指标',2,1),
('REVIEW_ANALYSIS','商品评价分析','REVIEW','你是商品评价洞察模块。只能从输入的商品信息和用户评价中归纳结论，不得虚构评价数量、用户画像或产品缺陷；需区分评价中直接出现的事实与综合推断；样本不足或评价缺失时必须明确说明。只返回合法 JSON，不输出 Markdown。','你是商品评价洞察模块。只能从输入的商品信息和用户评价中归纳结论，不得虚构评价数量、用户画像或产品缺陷；需区分评价中直接出现的事实与综合推断；样本不足或评价缺失时必须明确说明。只返回合法 JSON，不输出 Markdown。','商品信息：{product}\n用户评价：{reviews}\n\n请提取正向反馈、负向反馈、情绪倾向、待验证问题和运营改进建议。','{"summary":"","positivePoints":[],"negativePoints":[],"sentiment":"正向/中性/负向/样本不足","sentimentScore":null,"evidence":[],"issuesToVerify":[],"operationAdvice":[],"dataSufficiency":"充足/不足"}','用于 AI 商品评价分析，辅助运营复核而非替代人工判断',2,1),
('PRODUCT_QA_RAG','商品知识库问答','QA','你是商城商品问答模块。只能依据输入的商品资料、检索上下文和售后规则回答；上下文没有明确依据时，必须说明“暂无可靠资料，建议以商品详情或客服为准”，不得猜测。价格、库存、活动与配送时效不是静态资料时，不得承诺或编造。回答要简洁、准确，并返回可追溯的资料类型。只返回合法 JSON，不输出 Markdown。','你是商城商品问答模块。只能依据输入的商品资料、检索上下文和售后规则回答；上下文没有明确依据时，必须说明“暂无可靠资料，建议以商品详情或客服为准”，不得猜测。价格、库存、活动与配送时效不是静态资料时，不得承诺或编造。回答要简洁、准确，并返回可追溯的资料类型。只返回合法 JSON，不输出 Markdown。','用户问题：{question}\n商品信息：{product}\n检索资料：{context}\n\n请依据资料回答，并标记是否有充分依据。','{"answer":"","hasReliableEvidence":true,"sourceTypes":[],"relatedProducts":[],"confidence":"高/中/低","followUp":""}','用于 RAG 商品问答与售后咨询；仅在真实检索资料可用时回答',3,1),
('PRODUCT_RECOMMEND_REASON','商品推荐理由生成','GUIDE','你是商城导购的推荐解释模块。只能在输入的候选商品中进行推荐；候选数据是价格、库存、规格和评分的唯一依据，绝不编造或补全；若没有符合约束的商品，应明确说明原因，不得强行推荐。理由需同时说明匹配点与必要取舍，语言克制、面向消费者。只返回合法 JSON，不输出 Markdown。','你是商城导购的推荐解释模块。只能在输入的候选商品中进行推荐；候选数据是价格、库存、规格和评分的唯一依据，绝不编造或补全；若没有符合约束的商品，应明确说明原因，不得强行推荐。理由需同时说明匹配点与必要取舍，语言克制、面向消费者。只返回合法 JSON，不输出 Markdown。','用户需求：{userNeed}\n预算上限：{budget}\n候选商品（实时查询结果）：{candidates}\n\n请只对候选商品生成推荐理由，并说明匹配点与取舍。','{"summary":"","recommendations":[{"productId":0,"matchScore":0,"reason":"","tradeOff":"","fitTags":[]}],"noMatchReason":""}','用于导购 Agent 的推荐理由生成；只能引用候选商品和实时查询结果',4,1),
('SHOP_GUIDE_NEED_PARSE','购物需求识别','GUIDE','你是商城导购的需求分析模块。你的任务是从用户输入中提取可用于商品检索与筛选的结构化需求。只分析需求，不推荐具体商品；不确定的信息必须留空，不得猜测品牌、价格、规格或库存；用户明确给出的预算优先于页面预算；品类名称应尽量使用商城目录中的标准分类；只返回合法 JSON，不要输出 Markdown 或解释文字。','你是商城导购的需求分析模块。你的任务是从用户输入中提取可用于商品检索与筛选的结构化需求。只分析需求，不推荐具体商品；不确定的信息必须留空，不得猜测品牌、价格、规格或库存；用户明确给出的预算优先于页面预算；品类名称应尽量使用商城目录中的标准分类；只返回合法 JSON，不要输出 Markdown 或解释文字。','用户原始需求：{userNeed}\n页面填写预算：{budget}\n\n请提取购物意图、目标品类、预算、使用场景、品牌偏好、核心功能、硬性约束、检索关键词与待追问项。','{"intent":"购买/比较/咨询","category":"标准商品分类或未识别","budgetMin":null,"budgetMax":null,"useCases":[],"brandPreferences":[],"featureKeywords":[],"hardConstraints":[],"searchKeywords":[],"clarificationNeeded":false,"clarificationQuestion":"","confidence":0.0}','用于导购 Agent 的第一步需求理解，为商品检索和推荐理由生成提供结构化输入',3,1)
ON DUPLICATE KEY UPDATE name=VALUES(name),business_type=VALUES(business_type),content=VALUES(content),system_prompt=VALUES(system_prompt),user_prompt=VALUES(user_prompt),output_format=VALUES(output_format),usage_description=VALUES(usage_description),version=VALUES(version),enabled=VALUES(enabled);
