# Spring AI Retrieval Augmented Generation 实现路径

- 知识类型：卖点说明
- 关联商品：Spring AI RAG 应用实战指南（SP202606260019）
- 来源：<https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/retrieval-augmented-generation.html>

RAG 先把原始资料加载到向量库，再将用户问题转换为查询向量，检索相似资料并把上下文附加到提示词中。Spring AI 提供 QuestionAnswerAdvisor 与 RetrievalAugmentationAdvisor，可组合查询转换、文档检索和生成模块。

生产环境应记录来源、相似度、模型版本和检索耗时，回答只引用召回上下文；没有召回依据时应明确告知用户资料不足，而不是猜测。
