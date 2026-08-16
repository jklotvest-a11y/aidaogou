// 演示知识库原始资料。内容均为基于公开官方文档的中文摘要，方便本地演示与后续 RAG 切片。
import { catalog } from './catalog'
import { catalogImageMap } from './catalog-image-map'

export const knowledgeDocuments = [
  {
    id: 1001,
    productId: 21,
    productName: 'Vue 3 前端开发实战指南',
    productNo: 'SP202606260020',
    coverUrl: '/assets/products/product-021.jpg',
    knowledgeType: '卖点说明',
    title: 'Vue 3 Composition API 与 script setup 开发要点',
    sourceType: '用户上传',
    status: true,
    sortOrder: 1,
    updatedAt: '2026-08-15 10:20:00',
    fileName: 'vue3-composition-api.md',
    sourceUrl: 'https://vuejs.org/guide/extras/composition-api-faq',
    content: 'Vue 3 的 Composition API 由响应式 API、生命周期钩子和依赖注入等能力组成，适合在大型组件中复用状态逻辑。单文件组件推荐使用 <script setup>，可以减少样板代码并获得更直接的类型推断。将页面逻辑拆分为 composable 函数，有利于测试、复用和维护。'
  },
  {
    id: 1002,
    productId: 22,
    productName: 'Spring AI RAG 应用实战指南',
    productNo: 'SP202606260019',
    coverUrl: '/assets/products/product-022.jpg',
    knowledgeType: '卖点说明',
    title: 'Spring AI Retrieval Augmented Generation 实现路径',
    sourceType: '用户上传',
    status: true,
    sortOrder: 2,
    updatedAt: '2026-08-15 10:18:00',
    fileName: 'spring-ai-rag.md',
    sourceUrl: 'https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/api/retrieval-augmented-generation.html',
    content: 'RAG 先把原始资料加载到向量库，再将用户问题转换为查询向量，检索相似资料并把上下文附加到提示词中。Spring AI 提供 QuestionAnswerAdvisor 与 RetrievalAugmentationAdvisor，可组合查询转换、文档检索和生成模块。生产环境应记录来源、相似度、模型版本和检索耗时，确保回答可追溯。'
  },
  {
    id: 1003,
    productId: 23,
    productName: 'Java 21 编程与并发实战',
    productNo: 'SP202606260018',
    coverUrl: '/assets/products/product-023.jpg',
    knowledgeType: '卖点说明',
    title: 'Java 21 虚拟线程：适用场景与注意事项',
    sourceType: '用户上传',
    status: true,
    sortOrder: 3,
    updatedAt: '2026-08-15 10:16:00',
    fileName: 'java21-virtual-threads.md',
    sourceUrl: 'https://dev.java/learn/new-features/virtual-threads/',
    content: '虚拟线程在 Java 21 中正式可用，适合大量并发且主要等待网络或数据库 I/O 的任务。Executors.newVirtualThreadPerTaskExecutor() 可以为每个任务创建虚拟线程。虚拟线程不适合 CPU 密集型计算，也不应通过线程池复用；应针对数据库连接、外部服务调用等有限资源设置限流。'
  },
  {
    id: 1004,
    productId: 24,
    productName: 'MySQL 8 数据库优化指南',
    productNo: 'SP202606260017',
    coverUrl: '/assets/products/product-024.jpg',
    knowledgeType: '参数资料',
    title: 'MySQL 8 索引设计与执行计划检查清单',
    sourceType: '用户上传',
    status: true,
    sortOrder: 4,
    updatedAt: '2026-08-15 10:14:00',
    fileName: 'mysql8-index-optimization.md',
    sourceUrl: 'https://dev.mysql.com/doc/refman/8.0/en/mysql-indexes.html',
    content: '索引可以减少 WHERE 条件的扫描范围，也可用于连接、排序和分组。联合索引遵循最左前缀原则，索引并非越多越好，因为它会增加存储和写入维护成本。优化查询前应使用 EXPLAIN 检查执行计划，并结合实际选择性、数据规模和慢查询日志验证效果。'
  },
  {
    id: 1005,
    productId: 25,
    productName: 'AI Function Calling 工具中心设计',
    productNo: 'SP202606260016',
    coverUrl: '/assets/products/product-025.jpg',
    knowledgeType: '卖点说明',
    title: 'Function Calling 工具注册、校验与审计规范',
    sourceType: '用户上传',
    status: true,
    sortOrder: 5,
    updatedAt: '2026-08-15 10:12:00',
    fileName: 'function-calling-tool-center.md',
    sourceUrl: 'https://docs.spring.io/spring-ai/reference/api/tools.html',
    content: '工具中心把价格、库存、订单和售后规则等确定性数据封装成可调用函数。每个工具需要稳定的编码、入参 Schema、出参 Schema 和权限边界。调用日志应保存运行编号、工具编码、入参、出参、状态和耗时；模型提交的商品推荐必须由后端重新查询价格和库存后再落库。'
  },
  {
    id: 1006,
    productId: 26,
    productName: 'Embedding 向量检索入门',
    productNo: 'SP202606260015',
    coverUrl: '/assets/products/product-026.jpg',
    knowledgeType: '参数资料',
    title: '文本 Embedding、余弦相似度与 TopK 检索',
    sourceType: '用户上传',
    status: true,
    sortOrder: 6,
    updatedAt: '2026-08-15 10:10:00',
    fileName: 'embedding-similarity-search.md',
    sourceUrl: 'https://docs.spring.io/spring-ai/reference/api/vectordbs.html',
    content: 'Embedding 将文本映射为固定维度的向量，向量库通过相似度搜索返回语义相近的文档。知识切片应保留标题、来源、产品编号和权限等元数据，检索时使用 TopK 与相似度阈值控制上下文长度。相似度结果需要展示来源和置信信息，便于运营人员复核。'
  },
  {
    id: 1007,
    productId: 27,
    productName: 'Spring AI ETL 文档处理手册',
    productNo: 'SP202606260014',
    coverUrl: '/assets/products/product-027.webp',
    knowledgeType: '卖点说明',
    title: '原始文档到向量库的 ETL 流程',
    sourceType: '商品详情',
    status: true,
    sortOrder: 7,
    updatedAt: '2026-08-15 10:08:00',
    fileName: 'spring-ai-etl-pipeline.md',
    sourceUrl: 'https://docs.spring.io/spring-ai/reference/api/etl-pipeline.html',
    content: '文档入库可拆为读取、转换、切分和写入四个阶段。Markdown、TXT、PDF 和 DOCX 先转成统一的文本文档，再按语义边界切片，避免把表格、代码块和段落从中间截断。每次重建索引需要记录批次号、切片数量、Embedding 模型和失败原因。'
  },
  {
    id: 1008,
    productId: 28,
    productName: 'AI 导购知识标注规范',
    productNo: 'SP202606260013',
    coverUrl: '/assets/products/product-028.jpg',
    knowledgeType: '售后规则',
    title: '商品知识库资料标注与版本管理规范',
    sourceType: '用户上传',
    status: true,
    sortOrder: 8,
    updatedAt: '2026-08-15 10:06:00',
    fileName: 'knowledge-annotation-policy.md',
    sourceUrl: 'https://docs.spring.io/spring-ai/reference/2.0-SNAPSHOT/concepts.html',
    content: '知识资料至少标注产品、知识类型、来源、版本、发布时间和有效期。价格、库存和订单状态不写入静态知识片段，而是交给实时工具查询。售后内容要与规则表保持一致；资料下线时同步停用切片并保留审计记录。'
  }
]

// 把商城现有 140 条商品目录同步成商品知识库演示资料。后端可用时由
// migration-knowledge-management.sql 幂等写入 MySQL；后端不可用时页面仍能完整预览这批资料。
const productKnowledgeDocuments = catalog.flatMap((product) => {
  const productNo = product.productNo || `SP20260626${String(product.id).padStart(4, '0')}`
  const coverUrl = catalogImageMap[product.id] || product.cover || ''
  const description = product.description || product.desc || `${product.name}，${product.specs || '核心参数以商品详情页为准'}，适合${product.category || '日常'}使用。`
  const specs = product.specs || '核心参数以商品详情页为准。'
  const packageInfo = product.packageInfo || '主机、说明书、电源适配器、保修卡，具体以实际发货清单为准。'
  const afterSale = product.afterSale || '支持 7 天无理由退换；质量问题按品牌官方政策享受保修服务。'
  const aiSummary = product.aiSummary || product.sellingPoints || specs || `${product.category || '日常'}场景适用。`
  const base = {
    productId: product.id,
    productName: product.name,
    productNo,
    coverUrl,
    sourceType: '商品详情',
    status: true,
    updatedAt: '2026-08-15 16:00:00',
    sourceUrl: product.sourceUrl || `catalog://${productNo}`
  }
  const sortOrder = Number(product.sortOrder || product.id || 1) * 10
  return [
    { ...base, id: 200000 + product.id * 10 + 1, knowledgeType: '卖点说明', title: `${product.name} 商品详情`, fileName: `product-${product.id}-detail.md`, sortOrder, content: `商品编号：${productNo}\n商品名称：${product.name}\n品牌：${product.brand || '—'}\n商品类别：${product.category || '—'}\n商品介绍：${description}\n核心卖点：${product.sellingPoints || specs}\nAI 摘要：${aiSummary}\n来源说明：商城商品目录（京东/拼多多公开检索参考，具体 SKU、卖家、价格与库存需人工复核）。` },
    { ...base, id: 200000 + product.id * 10 + 2, knowledgeType: 'FAQ', title: `${product.name} 包装清单`, fileName: `product-${product.id}-package.md`, sortOrder: sortOrder + 1, content: `商品：${product.name}\n包装清单：${packageInfo}\n说明：包装清单以实际 SKU 和订单发货为准，详情页资料仅作导购问答参考。` },
    { ...base, id: 200000 + product.id * 10 + 3, knowledgeType: '售后规则', title: `${product.name} 售后说明`, fileName: `product-${product.id}-after-sale.md`, sortOrder: sortOrder + 2, content: `商品：${product.name}\n售后说明：${afterSale}\n规则提示：售后时效、退换条件和保修范围以平台售后规则及品牌官方政策为准。` },
    { ...base, id: 200000 + product.id * 10 + 4, knowledgeType: '参数资料', title: `${product.name} 规格参数`, fileName: `product-${product.id}-specs.md`, sortOrder: sortOrder + 3, content: `商品：${product.name}\n规格参数：${specs}\n分类：${product.category || '—'}\n适用场景：适合${product.category || '日常'}场景；购买前请结合真实 SKU、尺寸、版本和兼容性再次确认。` }
  ]
})

knowledgeDocuments.push(...productKnowledgeDocuments)

export const knowledgeChunks = knowledgeDocuments.flatMap((document) => [
  {
    id: document.id * 10 + 1,
    documentId: document.id,
    productName: document.productName,
    materialTitle: document.title,
    chunkTitle: `${document.title} · 核心概念`,
    knowledgeType: document.knowledgeType,
    content: document.content.slice(0, 116),
    tokenCount: 168 + (document.id % 7) * 13,
    embeddingModel: 'text-embedding-v4',
    vectorStatus: '可用',
    updatedAt: document.updatedAt
  },
  {
    id: document.id * 10 + 2,
    documentId: document.id,
    productName: document.productName,
    materialTitle: document.title,
    chunkTitle: `${document.title} · 实施建议`,
    knowledgeType: document.knowledgeType,
    content: `来源：${document.sourceUrl}。入库时保留产品编号、资料标题和来源 URL，检索回答必须回显可追溯来源。`,
    tokenCount: 92 + (document.id % 5) * 11,
    embeddingModel: 'text-embedding-v4',
    vectorStatus: '可用',
    updatedAt: document.updatedAt
  }
])
