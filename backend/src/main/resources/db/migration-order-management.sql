USE aidaogou;
SET NAMES utf8mb4;

-- 订单管理示例数据。可重复执行：订单号和订单明细均不会重复插入。
CREATE TABLE IF NOT EXISTS orders (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(64) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(32) NOT NULL,
  address_snapshot JSON,
  paid_at DATETIME,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_orders_user(user_id,created_at)
);

CREATE TABLE IF NOT EXISTS order_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  sku_id BIGINT,
  product_name VARCHAR(128),
  price_snapshot DECIMAL(12,2) NOT NULL,
  quantity INT NOT NULL,
  product_snapshot JSON,
  INDEX idx_order_item_order(order_id)
);

INSERT INTO orders(order_no,user_id,total_amount,paid_amount,status,address_snapshot,paid_at,created_at)
SELECT
  'OD202606261630000100',
  COALESCE((SELECT id FROM sys_user WHERE username='aaa' LIMIT 1), 1),
  7999.00,
  7999.00,
  'COMPLETED',
  JSON_OBJECT(
    'receiver','商城用户',
    'phone','18800009999',
    'province','上海市',
    'city','杭州市',
    'district','西湖区',
    'detail','文三路 1 号'
  ),
  '2026-06-26 16:30:08',
  '2026-06-26 16:30:00'
FROM dual
WHERE NOT EXISTS (
  SELECT 1 FROM orders WHERE order_no='OD202606261630000100'
);

INSERT INTO order_item(order_id,product_id,sku_id,product_name,price_snapshot,quantity,product_snapshot)
SELECT
  o.id,
  p.id,
  NULL,
  p.name,
  p.price,
  1,
  JSON_OBJECT(
    'productNo',p.product_no,
    'brand',p.brand,
    'category',p.category,
    'coverUrl',p.cover_url,
    'specs',p.specs
  )
FROM orders o
JOIN product p ON p.product_no='SP202606260001'
WHERE o.order_no='OD202606261630000100'
  AND NOT EXISTS (
    SELECT 1 FROM order_item oi WHERE oi.order_id=o.id
  );
