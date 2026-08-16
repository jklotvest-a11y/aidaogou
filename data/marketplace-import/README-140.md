# 140 个商品目录（京东 / 拼多多参考）

- 类目：手机通讯、健身装备、个护清洁、清洁电器、笔记本电脑、耳机音响、智能穿戴，每类 20 个，共 140 个。
- 来源：按公开京东搜索页与拼多多搜索页建立可追溯的参考 URL；商品页、SKU、卖家授权、实时价格和库存在正式上架前必须复核。
- 用户需求中的“服务电器”按截图中的“清洁电器”归档。
- 目录用于本地演示和导入前 staging，不代表平台已完成交易授权或价格承诺。
- MySQL 导入草稿见 `catalog-140-product.sql`；执行前请先按正式商品、品牌、图片和 SKU 规则复核并替换 `category_id` / `brand_id`。
- 商品图片已下载到 `frontend/public/assets/products/`，共 140 张，按 `product-001` 到 `product-140` 与目录 ID 一一对应。
- 图片来源与状态见 `catalog-140-image-manifest.json`：7 张来自可访问的京东商品页，其余为品牌/型号关键词图片检索结果；上线前请复核具体 SKU、授权和图片使用许可。
- 后端草稿图片更新 SQL 见 `catalog-140-image-update.sql`；本地演示前端已通过 `frontend/src/catalog-image-map.js` 自动绑定本地主图。
- 商品知识库原始资料由 `generate-product-knowledge.mjs` 生成到 `data/knowledge-base/products/`，共 140 份 Markdown；执行知识库迁移后每个商品拆成商品详情、包装清单、售后说明和规格参数 4 条资料，共 560 条。
