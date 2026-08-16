# AI 智能商城 RAG 原始知识资料

这里保存可导入“商品知识库”的原始 Markdown 资料。每份资料都由项目团队根据公开官方文档重新整理为中文摘要，不复制第三方文档正文；`sourceUrl` 用于追溯原始来源和后续人工复核。

## 文件清单

- `vue3-composition-api.md`：Vue 3 Composition API 与 `script setup`
- `spring-ai-rag.md`：Spring AI Retrieval Augmented Generation
- `java21-virtual-threads.md`：Java 21 虚拟线程
- `mysql8-index-optimization.md`：MySQL 8 索引与执行计划
- `function-calling-tool-center.md`：Function Calling 工具注册与审计
- `embedding-similarity-search.md`：Embedding、余弦相似度与 TopK
- `spring-ai-etl-pipeline.md`：文档读取、转换、切分和向量写入 ETL
- `knowledge-annotation-policy.md`：导购知识标注与版本管理
- `products/`：商城 140 个目录商品的原始详情资料（每个商品一份 Markdown，包含详情、卖点、规格、包装、售后和 AI 摘要）；`products/manifest.json` 记录批次数量。

## 导入建议

1. 在管理端“AI 知识库（RAG）/商品知识库”点击“新增资料”。
2. 选择 Markdown 文件，确认商品、知识类型、来源类型和状态，保存后进入“商品知识切片”。
3. 在切片页执行“按资料生成”，确认切片内容和元数据，再执行“生成全部向量”。
4. 在“Embedding 检索”输入问题，检查 TopK、相似度、模型和来源是否符合预期。

商城商品资料由 `data/marketplace-import/generate-product-knowledge.mjs` 从现有商品目录生成；后端初始化/迁移脚本会把每个商品拆成 4 条可检索资料，共 560 条。目录中的京东/拼多多链接属于公开搜索结果参考，需人工复核后再作为正式商品详情使用。

价格、库存、订单状态等实时字段不应写入静态资料，应由 Function Tool 查询后再交给 Agent 使用。
