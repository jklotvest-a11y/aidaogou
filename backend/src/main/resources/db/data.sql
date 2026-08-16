USE aidaogou;
INSERT INTO sys_user(username,password_hash,role,nickname,phone,email,avatar_url,status,deleted) VALUES
('aaa','$2y$10$sSWvNt0yi4G81TaRY1AMO.ka5JO2vuYnb2V9XPKY2v2Bo02tCq4/G','USER','张三','18800009999','buyer@aishop.com','',1,0),
('admin','$2y$10$CqeAalArj4Ic1SlPU82TQehkjhTuZG65r5OBQRM3F7JGD1Oez67XW','ADMIN','商城管理员','18899990011','admin@aishop.com','',1,0)
ON DUPLICATE KEY UPDATE nickname=VALUES(nickname),phone=VALUES(phone),email=VALUES(email),status=1,deleted=0;
INSERT INTO wallet(user_id,balance) SELECT id, CASE username WHEN 'aaa' THEN 12001.00 WHEN 'admin' THEN 34879.00 ELSE 0 END FROM sys_user WHERE username IN ('aaa','admin') ON DUPLICATE KEY UPDATE balance=VALUES(balance);
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '编程开发',0,'⌘',1,1,'Java、Vue、AI 应用开发类商品' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='编程开发');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '运动鞋服',0,'♟',2,1,'跑鞋、训练鞋和运动服饰' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='运动鞋服');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '护肤套装',0,'✦',3,1,'洁面、水乳、精华和面霜' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='护肤套装');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '清洁电器',0,'⌂',4,1,'扫地机器人、洗地机、吸尘器' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='清洁电器');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '手机通讯',0,'▣',5,1,'智能手机和手机配件' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='手机通讯');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '考试考证',0,'◈',6,1,'考研、公考、职业资格类资料' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='考试考证');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '健身装备',0,'◆',7,1,'瑜伽、筋膜枪、力量训练器材' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='健身装备');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '个护清洁',0,'✧',8,1,'电动牙刷、剃须刀、吹风机' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='个护清洁');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '厨房电器',0,'⌂',9,1,'电饭煲、空气炸锅、厨电' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='厨房电器');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '笔记本电脑',0,'▤',10,1,'办公、学习、设计和游戏笔记本' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='笔记本电脑');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '职场成长',0,'◇',11,1,'办公效率、职业技能和成长课程' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='职场成长');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '耳机音箱',0,'◉',12,1,'蓝牙耳机、降噪耳机和音箱' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='耳机音箱');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '智能穿戴',0,'⌚',13,1,'智能手表、手环和运动穿戴' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='智能穿戴');
INSERT INTO category(name,parent_id,icon,sort_order,status,description) SELECT '平板电脑',0,'▦',14,1,'平板电脑、手写笔和移动生产力设备' WHERE NOT EXISTS (SELECT 1 FROM category WHERE name='平板电脑');
INSERT INTO brand(name,logo_url,official_url,sort_order,status,description) VALUES
('Apple','', 'https://www.apple.com.cn/',1,1,'覆盖手机、电脑、耳机和智能穿戴的高端数码品牌'),
('华为','', 'https://consumer.huawei.com/cn/',2,1,'提供手机、电脑、穿戴和智慧生活设备'),
('小米','', 'https://www.mi.com/',3,1,'覆盖智能手机、家电和智能家居设备'),
('联想','', 'https://www.lenovo.com.cn/',4,1,'面向学习、办公和创作场景的电脑设备品牌'),
('戴森','', 'https://www.dyson.cn/',5,1,'覆盖清洁电器和个护电器的高端科技品牌'),
('美的','', 'https://www.midea.com.cn/',6,1,'覆盖厨房、清洁和生活家电的综合品牌'),
('雅诗兰黛','', 'https://www.esteelauder.com.cn/',7,1,'高端护肤与美容产品品牌'),
('欧莱雅','', 'https://www.lorealparis.com.cn/',8,1,'覆盖个护清洁与美妆护理的品牌'),
('Nike','', 'https://www.nike.com.cn/',9,1,'跑步、训练和生活方式运动装备品牌'),
('Adidas','', 'https://www.adidas.com.cn/',10,1,'运动鞋服与训练装备品牌'),
('Sony','', 'https://www.sony.com.cn/',11,1,'影音、耳机和数码设备品牌'),
('Bose','', 'https://www.bose.cn/',12,1,'降噪耳机与音箱品牌')
ON DUPLICATE KEY UPDATE logo_url=VALUES(logo_url),official_url=VALUES(official_url),sort_order=VALUES(sort_order),status=VALUES(status),description=VALUES(description);
INSERT INTO ai_model_config(name,provider,model_name,endpoint,api_key_encrypted,model_type,enabled) VALUES ('MiniMax 智能导购','MINIMAX','MiniMax-M2.7','https://api.minimaxi.com/v1','','CHAT',1),('百炼商品向量','BAILIAN','text-embedding-v4','https://dashscope.aliyuncs.com/compatible-mode/v1','','EMBEDDING',1);
INSERT INTO product(category_id,brand_id,name,brand,category,price,stock,rating,specs,description) VALUES ((SELECT id FROM category WHERE name='笔记本电脑'),(SELECT id FROM brand WHERE name='联想'),'轻薄办公本 Pro 14','联想','笔记本电脑',5299,18,4.90,'14英寸 · 32GB · 1TB SSD','轻便高效，适合办公、学习和轻量创作'),((SELECT id FROM category WHERE name='平板电脑'),(SELECT id FROM brand WHERE name='华为'),'Vision Tab 11','华为','平板电脑',2899,26,4.80,'11英寸 · 256GB · 手写笔','面向阅读、笔记与网课'),((SELECT id FROM category WHERE name='耳机音箱'),(SELECT id FROM brand WHERE name='Sony'),'Pulse 降噪耳机','Sony','耳机音箱',899,35,4.70,'主动降噪 · 36小时续航','通勤与在线会议的可靠搭档');
INSERT INTO after_sale_rule(title,content,keywords) VALUES ('标准售后规则','商品支持签收后 7 天无理由退货；质量问题可在签收后 15 天内申请售后。','退货,售后,质量问题');
INSERT INTO function_tool(code,name,description,parameters_schema) VALUES ('search_products','检索候选商品','按用途、预算与品类筛选商品',JSON_OBJECT()),('get_realtime_product','核验实时价格库存','查询真实价格和库存',JSON_OBJECT()),('get_order_status','查询订单状态','查询用户订单状态',JSON_OBJECT()),('submit_recommendation','提交推荐','提交经校验的商品推荐',JSON_OBJECT());
