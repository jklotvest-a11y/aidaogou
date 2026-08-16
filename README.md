# AI 智能商城导购平台

前后端分离的 3C 商城与可解释 AI 导购 Agent。用户端的登录、商品、收藏、购物车、测试钱包、下单、订单与评价均使用 MySQL 中的真实业务数据；后台覆盖商品、知识库、工具调用、Agent 运行和运营分析。

商城演示商品目录已补充为 7 类 × 20 条（共 140 条），数据与导入说明见 `data/marketplace-import/catalog-140.csv`、`data/marketplace-import/README-140.md`；运行时前端目录为 `frontend/src/catalog.js`。目录中的京东/拼多多链接是公开搜索结果参考，正式上架前仍需复核具体 SKU、卖家授权、价格和库存。

## 一键启动（推荐）

需要已启动 Docker Desktop。首次启动会自动建表并导入 140 条商品目录：

```bash
cp .env.example .env
docker compose -f deploy/docker-compose.yml --env-file .env up --build
```

打开 `http://localhost:8088/login`，使用测试账号 `aaa / 123456` 登录；管理端账号为 `admin / 123456`。后续在购物车、钱包、下单和评价页面的操作都会写入数据库。

停止服务使用 `docker compose -f deploy/docker-compose.yml down`；带 `-v` 会删除本地数据库卷，请仅在确认需要清空数据时使用。

## 本地开发

前端：

```bash
cd frontend && npm install && npm run dev
```

后端需要 JDK 21 和 Maven 3.8+：

```bash
mysql -uroot -p < backend/src/main/resources/db/schema.sql
mysql -uroot -p < backend/src/main/resources/db/data.sql
cd backend && mvn spring-boot:run
```

如果数据库已经初始化过，先执行一次兼容迁移（脚本可重复执行）：

```bash
mysql -uroot -p < backend/src/main/resources/db/migration-user-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-category-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-brand-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-product-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-product-catalog.sql
mysql -uroot -p < backend/src/main/resources/db/migration-order-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-review-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-after-sale-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-model-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-prompt-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-function-tool-management.sql
mysql -uroot -p < backend/src/main/resources/db/migration-knowledge-management.sql
```

管理端“用户管理”现在走真实 JDBC 数据：`GET /api/admin/users` 查询 `sys_user + wallet`，`POST /api/admin/users` 新增账号并以 BCrypt 保存密码、同时创建钱包，`PUT /api/admin/users/{id}` 编辑资料/重置密码/调整余额，`DELETE /api/admin/users/{id}` 执行停用（软删除）。初始化数据包含截图中的 `aaa / 张三` 与 `admin / 商城管理员`，演示密码均为 `123456`。前端在后端未启动时会显示本地演示数据，后端启动并连接 MySQL 后新增记录会直接入库。

管理端“商品分类”对应 `category` 表，初始化录入编程开发、运动鞋服、护肤套装、清洁电器、手机通讯、考试考证、健身装备、个护清洁、厨房电器、笔记本电脑、职场成长、耳机音箱、智能穿戴和平板电脑等现有商品分类。页面支持按名称/状态筛选、新增、编辑和停用；接口为 `GET/POST/PUT/DELETE /api/admin/categories`。

管理端“商品品牌”对应 `brand` 表，字段包括 Logo 地址、品牌名称、官网地址、排序、启用状态、品牌介绍和更新时间。初始化数据包含 Apple、华为、小米、联想、戴森、美的、雅诗兰黛、欧莱雅、Nike、Adidas、Sony、Bose 等商品目录品牌；页面支持按名称/状态筛选、新增、编辑和停用，接口为 `GET/POST/PUT/DELETE /api/admin/brands`。已有数据库执行 `migration-brand-management.sql` 后即可访问 `/manager/productBrand`，新增或编辑会写入真实数据库；后端未连接时前端使用本地演示数据，避免页面无法验收。

管理端“商品管理”对应 `product` 表，字段与页面截图一致：封面、相册、商品编号、商品名称、分类、品牌、售价、原价、库存、推荐、状态、排序、商品卖点、商品标签、规格参数、商品描述和操作。新增/编辑弹窗支持选择或直接输入新分类、新品牌；保存时会同时写入分类/品牌表（后端可用时）或本地演示数据，前面的分类、品牌列表和筛选项会自动同步。相册地址写入 `product_image` 表，图片上传在本地演示中即时预览；生产环境可将地址替换为对象存储 URL。`migration-product-catalog.sql` 会把现有京东/拼多多参考目录的 140 条商品同步到数据库（7 类 × 20 条），并补齐目录中用到的分类与品牌；接口为 `GET/POST/PUT/DELETE /api/admin/products`。页面支持名称/编号/分类/品牌/状态筛选、新增、编辑、批量下架，商品字段保存后会直接回写数据库。

管理端“商品详情与参数”对应商品详情字段和 `product_param` 表：左侧选择商品，右侧编辑商品详情、包装清单、售后说明和 AI 摘要，底部维护参数分组、参数名称、参数值、核心标记和排序。接口为 `GET/PUT /api/admin/product-details/{id}`、`POST/PUT/DELETE /api/admin/product-details/{id}/params`；详情字段由 `migration-product-management.sql` 补齐，140 条演示商品会由 `migration-product-catalog.sql` 预置通用摘要和四条结构化参数。

商品详情知识库会从现有 140 条商品目录批量生成基础资料：每个商品拆为商品详情、包装清单、售后说明、规格参数 4 条资料，共 560 条，写入 `knowledge_document` 并由切片脚本生成初始切片。管理端“商品知识库”也支持“从商品详情导入 / 一键导入全部商品”；正式上架前仍需复核来源页面、SKU、卖家、价格、库存和图片授权。

管理端“订单管理”对应 `orders` 与 `order_item` 表，页面按截图展示订单编号、下单用户、订单金额、件数、支付状态、收货信息和下单时间，详情弹窗展示收货快照与商品明细。接口为 `GET /api/admin/orders`（支持订单号、手机号、状态筛选）和 `GET /api/admin/orders/{id}`。`migration-order-management.sql` 会幂等写入示例订单 `OD202606261630000100`，已有数据库执行该迁移后即可在 `/manager/shopOrder` 查看真实订单。

管理端“商品评价”对应 `product_review` 表，页面支持按商品名称、订单编号、评分和审核状态筛选，详情查看和隐藏评价；接口为 `GET /api/admin/reviews`、`GET /api/admin/reviews/{id}`、`PUT /api/admin/reviews/{id}/status`。`migration-review-management.sql` 会为示例订单写入一条五星评价，前端未连接后端时也保留同一条演示评价。

管理端“售后规则”对应 `after_sale_rule` 表，页面支持按规则名称、规则类型、商品分类和启用状态筛选，并提供新增、编辑、详情和删除。初始化会写入七天无理由退货、数码换货、家电保修、订单退款和物流异常 5 条演示规则；接口为 `GET/POST/PUT/DELETE /api/admin/after-sale-rules`。`migration-after-sale-management.sql` 会为旧表补齐规则类型、适用场景、处理时效和排序字段，供 AI 售后问答与 RAG 检索使用。

管理端“AI 模型配置”按供应商、模型名称、类型、接口地址、温度、最大输出、状态、用途说明和更新时间展示；支持筛选、新增、编辑、删除和 API Key 脱敏保存。配置接口为 `GET/POST/PUT/DELETE /api/admin/model-configs`，连通性测试为 `POST /api/admin/model-configs/{id}/test`。当前支持 MiniMax/DeepSeek 对话模型与阿里云百炼 Embedding，`migration-model-management.sql` 会为旧表补齐温度、最大输出、用途说明和更新时间字段。

管理端“AI 基础配置”包含 AI 模型配置、Prompt 模板、Function Tool、商品工具调试和业务工具调试五个子模块。Prompt 模板支持按编码、名称和业务类型筛选，编辑系统提示词、用户提示词、输出格式和用途说明；“购物需求识别”默认模板会从 `{userQuestion}` 提取 `category、budgetMin、budgetMax、brandPreference、featureKeywords、riskPoint`，用于导购 Agent 的第一步需求理解。运行一次真实购物需求后可查看变量替换后的 Prompt、结构化需求、商品推荐和 Agent 执行时间线；接口为 `GET/POST/PUT/DELETE /api/admin/prompt-templates`，调试接口为 `POST /api/admin/prompt-templates/{id}/debug`。Function Tool 工具中心按截图维护 9 个商品、库存、用户和订单工具，支持筛选、新增、详情、编辑、批量删除和启停，接口为 `GET/POST/PUT/DELETE /api/admin/function-tools`；商品工具调试和业务工具调试统一使用 `POST /api/admin/tools/debug`。

访问 `http://localhost:5173/login`，登录页为整页布局。测试账号为 `aaa / 123456`，管理端为 `admin / 123456`。用户端和管理端右上角统一使用角色下拉菜单，可在“商城用户 / 管理端”之间切换，个人中心与退出登录也收纳在同一菜单。测试充值仅用于本地验证，严禁用于真实资金。

## 真实 AI 配置

复制 `.env.example` 为 `.env`，设置 `JWT_SECRET` 与独立的 `MODEL_CONFIG_ENCRYPTION_KEY`。默认关闭演示登录，启动后用真实的管理员账号 `admin / 123456` 登录；请在首次部署后立即通过后台更换测试密码。在“管理端 → AI 模型配置”中填写或修改以下两条配置：

- MiniMax：语言模型 / Agent，默认 Endpoint `https://api.minimaxi.com/v1`。
- 阿里云百炼：商品知识向量模型，默认 `text-embedding-v4` 与兼容模式 Endpoint `https://dashscope.aliyuncs.com/compatible-mode/v1`。

配置保存在 MySQL 的 `ai_model_config` 表中，API Key 使用 AES-GCM 加密，读取列表只会返回“已配置”状态，不会回传原始 Key。每种用途同时只有一条启用配置；管理员可在页面中编辑、启停或执行连通性测试。`/api/admin/**` 仅接受管理员 JWT。

生产环境必须使用密钥管理服务或注入式环境变量，限制管理端访问来源，并把本地文件存储替换为 OSS/MinIO/S3。

## Docker

安装 Docker 后，在项目根目录执行：

```bash
docker compose -f deploy/docker-compose.yml --env-file .env up --build
```

前端为 `http://localhost:8088`，后端为 `http://localhost:8080`。部署前请替换所有示例密码，并为 MySQL 配置持久卷备份。

 Docker 的全新 MySQL 卷会按 `01-schema.sql`、`02-data.sql`、`03-product-management.sql`、`04-product-catalog.sql`、`05-order-management.sql`、`06-review-management.sql`、`07-after-sale-management.sql`、`08-model-management.sql`、`09-prompt-management.sql`、`10-function-tool-management.sql` 自动初始化商品管理字段、140 条目录、示例订单、示例评价、售后规则、模型配置字段、Prompt 模板和 Function Tool；已有数据卷不会重复执行 init 脚本，请按上面的迁移命令手动补齐。
