# Java 21 虚拟线程：适用场景与注意事项

- 知识类型：卖点说明
- 关联商品：Java 21 编程与并发实战（SP202606260018）
- 来源：<https://dev.java/learn/new-features/virtual-threads/>

虚拟线程在 Java 21 中正式可用，适合大量并发且主要等待网络或数据库 I/O 的任务。`Executors.newVirtualThreadPerTaskExecutor()` 可以为每个任务创建虚拟线程。

虚拟线程不适合 CPU 密集型计算，也不应通过线程池复用；应针对数据库连接、外部模型服务调用等有限资源设置限流、超时和熔断。Agent 循环还需要设置最大轮数，避免异常工具重复调用。
