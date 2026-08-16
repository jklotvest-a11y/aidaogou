USE aidaogou;
SET NAMES utf8mb4;

-- 商品评价示例数据。与订单示例绑定，可重复执行。
CREATE TABLE IF NOT EXISTS product_review (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_item_id BIGINT NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  score TINYINT NOT NULL,
  content TEXT,
  images_json JSON,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_review_product(product_id)
);

INSERT INTO product_review(order_item_id,user_id,product_id,score,content,status,created_at)
SELECT
  oi.id,
  COALESCE((SELECT id FROM sys_user WHERE username='aaa' LIMIT 1), 1),
  oi.product_id,
  5,
  '手机拍照和视频表现很好，系统流畅，续航也不错，整体体验很满意。',
  1,
  '2026-06-26 20:00:00'
FROM order_item oi
JOIN orders o ON o.id=oi.order_id
WHERE o.order_no='OD202606261630000100'
  AND NOT EXISTS (
    SELECT 1 FROM product_review r WHERE r.order_item_id=oi.id
  )
LIMIT 1;
