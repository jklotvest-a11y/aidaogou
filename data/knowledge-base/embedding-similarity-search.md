# 文本 Embedding、余弦相似度与 TopK 检索

- 知识类型：参数资料
- 关联商品：Embedding 向量检索入门（SP202606260015）
- 来源：<https://docs.spring.io/spring-ai/reference/api/vectordbs.html>

Embedding 将文本映射为固定维度的向量，向量库通过相似度搜索返回语义相近的文档。知识切片应保留标题、来源、产品编号和权限等元数据，检索时使用 TopK 与相似度阈值控制上下文长度。

相似度结果需要展示来源和置信信息，便于运营人员复核。不同 Embedding 模型或维度不能混用同一个索引；重建向量时应记录模型、维度、批次号和失败原因。
