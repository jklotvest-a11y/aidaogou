# 原始文档到向量库的 ETL 流程

- 知识类型：卖点说明
- 关联商品：Spring AI ETL 文档处理手册（SP202606260014）
- 来源：<https://docs.spring.io/spring-ai/reference/api/etl-pipeline.html>

文档入库可拆为读取、转换、切分和写入四个阶段。Markdown、TXT、PDF 和 DOCX 先转成统一的文本 Document，再按语义边界切片，避免把表格、代码块和段落从中间截断。

每次重建索引需要记录批次号、切片数量、Embedding 模型和失败原因。原始文件与切片内容应保留关联，方便用户在管理端查看来源和重新生成。
