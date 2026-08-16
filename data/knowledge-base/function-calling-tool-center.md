# Function Calling 工具注册、校验与审计规范

- 知识类型：卖点说明
- 关联商品：AI Function Calling 工具中心设计（SP202606260016）
- 来源：<https://docs.spring.io/spring-ai/reference/api/tools.html>

工具中心把价格、库存、订单和售后规则等确定性数据封装成可调用函数。每个工具需要稳定的编码、入参 Schema、出参 Schema 和权限边界。

调用日志应保存运行编号、工具编码、入参、出参、状态和耗时；模型提交的商品推荐必须由后端重新查询价格和库存后再落库。工具失败时返回结构化错误，Agent 可以结束并向用户解释，而不是伪造成功结果。
