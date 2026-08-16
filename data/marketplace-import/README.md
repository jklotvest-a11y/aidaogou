# 电商商品采集批次

此目录用于保存导入 AI 智能商城前的商品采集数据。

当前商城演示目录已扩充为 `catalog-140.csv`：手机通讯、健身装备、个护清洁、清洁电器、笔记本电脑、耳机音响、智能穿戴 7 个类目，每类 20 条，共 140 条；前端运行时目录位于 `frontend/src/catalog.js`。

## 当前批次

`catalog-60-staging.csv` 已记录 60 条候选商品：手机、笔记本、耳机各 20 条；京东、拼多多各 10 条。该文件是采集暂存区，**不是可直接上架的正式商品表**。

## 规划文件

- `catalog-60-import.sql`：审核完成后生成的 MySQL 导入脚本。
- `sources.md`：每条商品对应的平台来源链接与采集时间。

## CSV 字段

`source_platform,source_url,collected_at,category,brand,name,specs,reference_price,price_currency,source_status,review_note`

价格会标注为采集时参考价；库存、销量、评价与图片仅在能够确认来源时才会记录。所有条目在导入 `product` 表前需要完成卖家、规格变体与实时价格复核。
