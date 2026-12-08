-- 云选商城 初始化脚本（MySQL 8）
CREATE DATABASE IF NOT EXISTS mall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE mall;
SET NAMES utf8mb4;

DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS mall_order;
DROP TABLE IF EXISTS cart_item;
DROP TABLE IF EXISTS address;
DROP TABLE IF EXISTS product_sku;
DROP TABLE IF EXISTS product_audit;
DROP TABLE IF EXISTS op_log;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS banner;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS app_user;
DROP TABLE IF EXISTS mall_config;
DROP TABLE IF EXISTS admin;

CREATE TABLE admin (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password VARCHAR(128) NOT NULL,
  nickname VARCHAR(64) DEFAULT '',
  avatar VARCHAR(255) DEFAULT '',
  role VARCHAR(32) DEFAULT 'ADMIN',
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE app_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  openid VARCHAR(80) NOT NULL UNIQUE,
  nickname VARCHAR(64) DEFAULT '云选用户',
  avatar VARCHAR(255) DEFAULT '',
  phone VARCHAR(20) DEFAULT '',
  gender TINYINT DEFAULT 0,
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  last_login_at DATETIME NULL
) ENGINE=InnoDB;

CREATE TABLE category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(64) NOT NULL,
  icon VARCHAR(255) DEFAULT '',
  sort INT DEFAULT 0,
  status TINYINT DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(128) NOT NULL,
  subtitle VARCHAR(255) DEFAULT '',
  cover VARCHAR(255) NOT NULL,
  images TEXT,
  detail MEDIUMTEXT,
  price DECIMAL(10,2) NOT NULL,
  original_price DECIMAL(10,2) DEFAULT NULL,
  stock INT DEFAULT 0,
  sales INT DEFAULT 0,
  status TINYINT DEFAULT 1,
  sort INT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_product_category (category_id)
) ENGINE=InnoDB;

CREATE TABLE product_sku (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  stock INT DEFAULT 0,
  sales INT DEFAULT 0,
  sort INT DEFAULT 0,
  KEY idx_sku_product (product_id)
) ENGINE=InnoDB;

CREATE TABLE product_audit (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  product_name VARCHAR(128) DEFAULT '',
  action VARCHAR(16) NOT NULL,
  payload MEDIUMTEXT,
  status TINYINT NOT NULL DEFAULT 0,
  submitter_id BIGINT NOT NULL,
  submitter_name VARCHAR(64) DEFAULT '',
  reviewer_id BIGINT NULL,
  reviewer_name VARCHAR(64) DEFAULT '',
  review_comment VARCHAR(255) DEFAULT '',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  reviewed_at DATETIME NULL,
  KEY idx_audit_product (product_id),
  KEY idx_audit_status (status)
) ENGINE=InnoDB;

CREATE TABLE op_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  admin_id BIGINT,
  admin_name VARCHAR(64) DEFAULT '',
  module VARCHAR(32) DEFAULT '',
  action VARCHAR(32) DEFAULT '',
  target_id BIGINT NULL,
  target_name VARCHAR(128) DEFAULT '',
  detail MEDIUMTEXT,
  ip VARCHAR(64) DEFAULT '',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  KEY idx_log_module (module, created_at)
) ENGINE=InnoDB;

CREATE TABLE banner (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(128) DEFAULT '',
  subtitle VARCHAR(255) DEFAULT '',
  image VARCHAR(255) NOT NULL,
  link_type TINYINT DEFAULT 0,
  link_value VARCHAR(64) DEFAULT '',
  sort INT DEFAULT 0,
  status TINYINT DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE mall_config (
  config_key VARCHAR(64) PRIMARY KEY,
  config_value VARCHAR(500) NOT NULL DEFAULT '',
  remark VARCHAR(255) DEFAULT ''
) ENGINE=InnoDB;

CREATE TABLE cart_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  quantity INT NOT NULL DEFAULT 1,
  selected TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_cart_user_sku (user_id, sku_id)
) ENGINE=InnoDB;

CREATE TABLE address (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  receiver VARCHAR(64) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  province VARCHAR(64) NOT NULL,
  city VARCHAR(64) NOT NULL,
  district VARCHAR(64) NOT NULL,
  detail VARCHAR(255) NOT NULL,
  is_default TINYINT DEFAULT 0,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  KEY idx_address_user (user_id)
) ENGINE=InnoDB;

CREATE TABLE mall_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(40) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  pay_amount DECIMAL(10,2) NOT NULL,
  freight DECIMAL(10,2) DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 0,
  receiver VARCHAR(64) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  address VARCHAR(255) NOT NULL,
  remark VARCHAR(255) DEFAULT '',
  pay_time DATETIME NULL,
  ship_time DATETIME NULL,
  finish_time DATETIME NULL,
  cancel_time DATETIME NULL,
  tracking_company VARCHAR(64) DEFAULT '',
  tracking_no VARCHAR(64) DEFAULT '',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  KEY idx_order_user (user_id),
  KEY idx_order_status (status),
  KEY idx_order_pay (pay_time)
) ENGINE=InnoDB;

CREATE TABLE order_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  sku_id BIGINT NOT NULL,
  product_name VARCHAR(128) NOT NULL,
  sku_name VARCHAR(64) DEFAULT '',
  cover VARCHAR(255) DEFAULT '',
  price DECIMAL(10,2) NOT NULL,
  quantity INT NOT NULL,
  total DECIMAL(10,2) NOT NULL,
  KEY idx_item_order (order_id)
) ENGINE=InnoDB;

-- 分类
INSERT INTO category (id, name, icon, sort, status, created_at) VALUES
(1, '数码影音', '', 1, 1, NOW() - INTERVAL 120 DAY),
(2, '家居生活', '', 2, 1, NOW() - INTERVAL 120 DAY),
(3, '箱包出行', '', 3, 1, NOW() - INTERVAL 120 DAY),
(4, '美妆个护', '', 4, 1, NOW() - INTERVAL 120 DAY);

-- 商品
INSERT INTO product (id, category_id, name, subtitle, cover, images, detail, price, original_price, stock, sales, status, sort, created_at, updated_at) VALUES
(1, 1, '云感降噪耳机 Pro', '-42dB 深度降噪 · 40h 超长续航', '/images/products/p1.jpg', '/images/products/p1.jpg',
 '<h3>沉浸式聆听体验</h3><p>双馈混合降噪，最高降低 42dB 环境噪音。轻至 240g 的云感佩戴，一次充电畅听 40 小时。</p><ul><li>蓝牙 5.4 低延迟连接</li><li>IPX5 级防水</li><li>双设备无缝切换</li><li>支持快充：10 分钟畅听 4 小时</li></ul>',
 399.00, 599.00, 150, 1286, 1, 10, NOW() - INTERVAL 90 DAY, NOW()),
(2, 1, '极光智能手表 S2', '1.43 英寸 AMOLED · 血氧心率监测', '/images/products/p2.jpg', '/images/products/p2.jpg',
 '<h3>腕上健康管家</h3><p>1.43 英寸 AMOLED 高清屏，支持心率、血氧、睡眠全天候监测，内置 100+ 运动模式。</p><ul><li>5ATM 游泳级防水</li><li>14 天超长续航</li><li>来电消息提醒</li></ul>',
 699.00, 899.00, 80, 864, 1, 9, NOW() - INTERVAL 90 DAY, NOW()),
(3, 2, '手冲便携咖啡机', '清晨仪式感 · 一杯好咖啡', '/images/products/p3.jpg', '/images/products/p3.jpg',
 '<h3>随时随地的手冲仪式</h3><p>一体化设计，仅需 3 分钟即可享受一杯精品手冲。原木手柄，握感温润。</p><ul><li>食品级玻璃壶身</li><li>兼容胶囊与咖啡粉</li><li>可拆卸清洗</li></ul>',
 259.00, 319.00, 55, 432, 1, 8, NOW() - INTERVAL 80 DAY, NOW()),
(4, 3, '轻旅极简双肩包', '15.6 英寸电脑仓 · 防泼水面料', '/images/products/p4.jpg', '/images/products/p4.jpg',
 '<h3>轻装出发</h3><p>仅 620g 的轻量设计，防泼水面料从容应对天气变化，独立电脑仓保护你的设备。</p><ul><li>15.6 英寸独立电脑仓</li><li>隐藏式防盗口袋</li><li>可套拉杆箱设计</li></ul>',
 329.00, 429.00, 80, 673, 1, 7, NOW() - INTERVAL 80 DAY, NOW()),
(5, 2, '白桃乌龙香薰礼盒', '无火香薰 · 治愈系居家好物', '/images/products/p5.jpg', '/images/products/p5.jpg',
 '<h3>让家有记忆里的香气</h3><p>白桃与乌龙的前调清甜，尾调木质温润，搭配陶瓷香薰瓶，安静释放 60 天。</p><ul><li>天然植物精油</li><li>无火安全设计</li><li>附赠 3 支扩香藤条</li></ul>',
 129.00, 169.00, 120, 986, 1, 6, NOW() - INTERVAL 70 DAY, NOW()),
(6, 1, '青轴机械键盘 87 键', 'PBT 键帽 · 三模连接', '/images/products/p6.jpg', '/images/products/p6.jpg',
 '<h3>敲击的愉悦感</h3><p>热插拔轴座设计，PBT 双色键帽经久耐磨，支持有线 / 蓝牙 / 2.4G 三模连接。</p><ul><li>全键无冲</li><li>RGB 背光</li><li>人体工学倾角</li></ul>',
 459.00, 549.00, 50, 318, 1, 5, NOW() - INTERVAL 70 DAY, NOW()),
(7, 2, '太空铝保温杯 480ml', '12h 保温 · 一手可握', '/images/products/p7.jpg', '/images/products/p7.jpg',
 '<h3>冷热皆宜的陪伴</h3><p>食品级 316 不锈钢内胆，12 小时长效保温，杯身仅 230g。</p><ul><li>一键弹盖</li><li>密封防漏</li><li>附提绳挂环</li></ul>',
 99.00, 139.00, 280, 1532, 1, 4, NOW() - INTERVAL 60 DAY, NOW()),
(8, 1, '复古蓝牙音箱', '胡桃木质感 · 360° 环绕声', '/images/products/p8.jpg', '/images/products/p8.jpg',
 '<h3>把音乐变成风景</h3><p>天然胡桃木箱体，还原温暖醇厚的声音，复古旋钮设计，颜值与音质并存。</p><ul><li>蓝牙 5.3</li><li>12 小时续航</li><li>支持 AUX 输入</li></ul>',
 299.00, 399.00, 36, 548, 1, 3, NOW() - INTERVAL 60 DAY, NOW()),
(9, 4, '氨基酸洁面慕斯', '温和清洁 · 敏感肌可用', '/images/products/p9.jpg', '/images/products/p9.jpg',
 '<h3>云朵般的温柔清洁</h3><p>氨基酸表活配方，绵密泡沫温和带走多余油脂，洗后不紧绷。</p><ul><li>弱酸性配方</li><li>无酒精无皂基</li><li>敏感肌友好</li></ul>',
 89.00, 119.00, 200, 735, 1, 2, NOW() - INTERVAL 50 DAY, NOW());

-- 商品规格
INSERT INTO product_sku (id, product_id, name, price, stock, sales, sort) VALUES
(1, 1, '曜石黑', 399.00, 86, 800, 0),
(2, 1, '云雾白', 399.00, 64, 486, 1),
(3, 2, '曜石黑', 699.00, 42, 520, 0),
(4, 2, '冰川银', 699.00, 38, 344, 1),
(5, 3, '原木色', 259.00, 55, 432, 0),
(6, 4, '浅雾灰', 329.00, 47, 420, 0),
(7, 4, '曜石黑', 329.00, 33, 253, 1),
(8, 5, '白桃乌龙', 129.00, 120, 986, 0),
(9, 6, '奶油白', 459.00, 28, 201, 0),
(10, 6, '深空灰', 459.00, 22, 117, 1),
(11, 7, '珍珠白', 99.00, 150, 902, 0),
(12, 7, '抹茶绿', 99.00, 130, 630, 1),
(13, 8, '胡桃木', 299.00, 36, 548, 0),
(14, 9, '温和型', 89.00, 120, 500, 0),
(15, 9, '清爽型', 89.00, 80, 235, 1);

-- 轮播
INSERT INTO banner (id, title, subtitle, image, link_type, link_value, sort, status) VALUES
(1, '新品首发', '极光降噪耳机 · 沉浸聆听新境界', '/images/banners/b1.jpg', 1, '1', 1, 1),
(2, '居家好物节', '把生活过成喜欢的样子', '/images/banners/b2.jpg', 2, '2', 2, 1),
(3, '出行装备指南', '轻装出发，自在探索', '/images/banners/b3.jpg', 2, '3', 3, 1);

-- 系统配置
INSERT INTO mall_config (config_key, config_value, remark) VALUES
('mallName', '云选商城', '商城名称'),
('servicePhone', '400-800-8888', '客服电话'),
('serviceHours', '每日 9:00 - 21:00', '客服服务时间'),
('aboutText', '云选商城 · 精选好物，品质生活。', '关于文案'),
('freightAmount', '8.00', '运费金额(元)'),
('freeFreightThreshold', '99.00', '包邮门槛(元)'),
('orderTimeoutMinutes', '30', '待付款超时关单(分钟)'),
('autoConfirmDays', '7', '发货后自动确认收货(天)');

-- 用户
INSERT INTO app_user (id, openid, nickname, avatar, phone, gender, status, created_at, last_login_at) VALUES
(1, 'seed_u1', '阿泽', '', '138****2001', 1, 1, NOW() - INTERVAL 90 DAY, NOW() - INTERVAL 2 HOUR),
(2, 'seed_u2', '小鹿不迷路', '', '139****2002', 2, 1, NOW() - INTERVAL 75 DAY, NOW() - INTERVAL 1 DAY),
(3, 'seed_u3', 'Momo酱', '', '137****2003', 2, 1, NOW() - INTERVAL 60 DAY, NOW() - INTERVAL 5 HOUR),
(4, 'seed_u4', '江屿', '', '136****2004', 1, 1, NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 3 HOUR),
(5, 'seed_u5', '一颗奶糖', '', '135****2005', 2, 0, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 3 DAY);

-- 地址
INSERT INTO address (id, user_id, receiver, phone, province, city, district, detail, is_default, created_at) VALUES
(1, 1, '张泽', '13800138001', '上海市', '上海市', '浦东新区', '世纪大道 100 号 环球金融中心 28F', 1, NOW() - INTERVAL 80 DAY),
(2, 2, '李鹿', '13900139002', '浙江省', '杭州市', '西湖区', '文三路 88 号 未来科技大厦 301', 1, NOW() - INTERVAL 70 DAY),
(3, 3, '王默默', '13700137003', '广东省', '深圳市', '南山区', '科技园南区 深南大道 9988 号', 1, NOW() - INTERVAL 55 DAY);

-- 订单
INSERT INTO mall_order (id, order_no, user_id, total_amount, pay_amount, freight, status, receiver, phone, address, remark, pay_time, ship_time, finish_time, cancel_time, tracking_company, tracking_no, created_at) VALUES
(1,  'M202612010001', 1, 399.00, 399.00, 0, 3, '张泽', '13800138001', '上海市上海市浦东新区世纪大道 100 号 环球金融中心 28F', '',        NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 4 DAY, NULL, '顺丰速运', 'SF1023001122334', NOW() - INTERVAL 6 DAY - INTERVAL 30 MINUTE),
(2,  'M202612010002', 2, 327.00, 327.00, 0, 3, '李鹿', '13900139002', '浙江省杭州市西湖区文三路 88 号 未来科技大厦 301', '放前台即可', NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 3 DAY, NULL, '中通快递', 'ZT7788990011223', NOW() - INTERVAL 5 DAY - INTERVAL 20 MINUTE),
(3,  'M202612020001', 3, 699.00, 699.00, 0, 3, '王默默', '13700137003', '广东省深圳市南山区科技园南区 深南大道 9988 号', '',        NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 DAY, NULL, '顺丰速运', 'SF1023004455667', NOW() - INTERVAL 4 DAY - INTERVAL 40 MINUTE),
(4,  'M202612020002', 1, 259.00, 259.00, 0, 3, '张泽', '13800138001', '上海市上海市浦东新区世纪大道 100 号 环球金融中心 28F', '',        NOW() - INTERVAL 4 DAY - INTERVAL 2 HOUR, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 1 DAY, NULL, '圆通速递', 'YT5566778899001', NOW() - INTERVAL 4 DAY - INTERVAL 3 HOUR),
(5,  'M202612030001', 4, 459.00, 459.00, 0, 2, '陈屿', '13600136004', '江苏省南京市鼓楼区 中山北路 168 号', '',        NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 2 DAY, NULL, NULL, '顺丰速运', 'SF1023007788990', NOW() - INTERVAL 3 DAY - INTERVAL 15 MINUTE),
(6,  'M202612040001', 2, 329.00, 329.00, 0, 2, '李鹿', '13900139002', '浙江省杭州市西湖区文三路 88 号 未来科技大厦 301', '',        NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 1 DAY, NULL, NULL, '中通快递', 'ZT7788990044556', NOW() - INTERVAL 2 DAY - INTERVAL 50 MINUTE),
(7,  'M202612040002', 5, 299.00, 299.00, 0, 1, '糖糖', '13500135005', '北京市朝阳区望京西路 28 号', '',        NOW() - INTERVAL 2 DAY - INTERVAL 3 HOUR, NULL, NULL, NULL, '', '', NOW() - INTERVAL 2 DAY - INTERVAL 4 HOUR),
(8,  'M202612060001', 3, 399.00, 399.00, 0, 1, '王默默', '13700137003', '广东省深圳市南山区科技园南区 深南大道 9988 号', '请尽快发货', NOW() - INTERVAL 2 HOUR, NULL, NULL, NULL, '', '', NOW() - INTERVAL 3 HOUR),
(9,  'M202612070001', 1, 307.00, 307.00, 0, 1, '张泽', '13800138001', '上海市上海市浦东新区世纪大道 100 号 环球金融中心 28F', '',        NOW() - INTERVAL 5 HOUR, NULL, NULL, NULL, '', '', NOW() - INTERVAL 6 HOUR),
(10, 'M202612070002', 4, 99.00, 99.00, 0, 0, '陈屿', '13600136004', '江苏省南京市鼓楼区 中山北路 168 号', '',        NULL, NULL, NULL, NULL, '', '', NOW() - INTERVAL 5 MINUTE),
(11, 'M202612040003', 5, 259.00, 259.00, 0, 4, '糖糖', '13500135005', '北京市朝阳区望京西路 28 号', '',        NULL, NULL, NULL, NOW() - INTERVAL 3 DAY, '', '', NOW() - INTERVAL 3 DAY - INTERVAL 2 HOUR),
(12, 'M202612010003', 2, 699.00, 699.00, 0, 3, '李鹿', '13900139002', '浙江省杭州市西湖区文三路 88 号 未来科技大厦 301', '',        NOW() - INTERVAL 6 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY - INTERVAL 6 HOUR, NULL, '顺丰速运', 'SF1023009900112', NOW() - INTERVAL 6 DAY - INTERVAL 6 HOUR),
(13, 'M202612060002', 3, 267.00, 267.00, 0, 3, '王默默', '13700137003', '广东省深圳市南山区科技园南区 深南大道 9988 号', '',        NOW() - INTERVAL 30 HOUR, NOW() - INTERVAL 20 HOUR, NOW() - INTERVAL 2 HOUR, NULL, '中通快递', 'ZT7788990066778', NOW() - INTERVAL 31 HOUR),
(14, 'M202612060003', 4, 299.00, 299.00, 0, 3, '陈屿', '13600136004', '江苏省南京市鼓楼区 中山北路 168 号', '',        NOW() - INTERVAL 26 HOUR, NOW() - INTERVAL 10 HOUR, NOW() - INTERVAL 1 HOUR, NULL, '圆通速递', 'YT5566778822334', NOW() - INTERVAL 27 HOUR),
(15, 'M202612070003', 5, 459.00, 459.00, 0, 0, '糖糖', '13500135005', '北京市朝阳区望京西路 28 号', '',        NULL, NULL, NULL, NULL, '', '', NOW() - INTERVAL 12 MINUTE),
(16, 'M202612070004', 1, 699.00, 699.00, 0, 1, '张泽', '13800138001', '上海市上海市浦东新区世纪大道 100 号 环球金融中心 28F', '',        NOW() - INTERVAL 30 MINUTE, NULL, NULL, NULL, '', '', NOW() - INTERVAL 40 MINUTE),
(17, 'M202612070005', 2, 258.00, 258.00, 0, 2, '李鹿', '13900139002', '浙江省杭州市西湖区文三路 88 号 未来科技大厦 301', '',        NOW() - INTERVAL 3 HOUR, NOW() - INTERVAL 1 HOUR, NULL, NULL, '顺丰速运', 'SF1023003344556', NOW() - INTERVAL 6 HOUR),
(18, 'M202612060004', 4, 459.00, 459.00, 0, 3, '陈屿', '13600136004', '江苏省南京市鼓楼区 中山北路 168 号', '',        NOW() - INTERVAL 30 HOUR - INTERVAL 6 HOUR, NOW() - INTERVAL 20 HOUR, NOW() - INTERVAL 2 HOUR, NULL, '中通快递', 'ZT7788990088990', NOW() - INTERVAL 31 HOUR),
(19, 'M202612060005', 3, 329.00, 329.00, 0, 3, '王默默', '13700137003', '广东省深圳市南山区科技园南区 深南大道 9988 号', '',        NOW() - INTERVAL 26 HOUR - INTERVAL 4 HOUR, NOW() - INTERVAL 10 HOUR, NOW() - INTERVAL 1 HOUR, NULL, '圆通速递', 'YT5566778855667', NOW() - INTERVAL 27 HOUR),
(20, 'M202612050001', 5, 399.00, 399.00, 0, 3, '糖糖', '13500135005', '北京市朝阳区望京西路 28 号', '',        NOW() - INTERVAL 26 HOUR - INTERVAL 10 HOUR, NOW() - INTERVAL 20 HOUR, NOW() - INTERVAL 20 HOUR, NULL, '顺丰速运', 'SF1023005566778', NOW() - INTERVAL 27 HOUR);

-- 订单明细
INSERT INTO order_item (id, order_id, product_id, sku_id, product_name, sku_name, cover, price, quantity, total) VALUES
(1,  1,  1, 1,  '云感降噪耳机 Pro', '曜石黑', '/images/products/p1.jpg', 399.00, 1, 399.00),
(2,  2,  7, 11, '太空铝保温杯 480ml', '珍珠白', '/images/products/p7.jpg', 99.00, 2, 198.00),
(3,  2,  5, 8,  '白桃乌龙香薰礼盒', '白桃乌龙', '/images/products/p5.jpg', 129.00, 1, 129.00),
(4,  3,  2, 3,  '极光智能手表 S2', '曜石黑', '/images/products/p2.jpg', 699.00, 1, 699.00),
(5,  4,  3, 5,  '手冲便携咖啡机', '原木色', '/images/products/p3.jpg', 259.00, 1, 259.00),
(6,  5,  6, 9,  '青轴机械键盘 87 键', '奶油白', '/images/products/p6.jpg', 459.00, 1, 459.00),
(7,  6,  4, 6,  '轻旅极简双肩包', '浅雾灰', '/images/products/p4.jpg', 329.00, 1, 329.00),
(8,  7,  8, 13, '复古蓝牙音箱', '胡桃木', '/images/products/p8.jpg', 299.00, 1, 299.00),
(9,  8,  1, 1,  '云感降噪耳机 Pro', '曜石黑', '/images/products/p1.jpg', 399.00, 1, 399.00),
(10, 9,  5, 8,  '白桃乌龙香薰礼盒', '白桃乌龙', '/images/products/p5.jpg', 129.00, 1, 129.00),
(11, 9,  9, 14, '氨基酸洁面慕斯', '温和型', '/images/products/p9.jpg', 89.00, 2, 178.00),
(12, 10, 7, 11, '太空铝保温杯 480ml', '珍珠白', '/images/products/p7.jpg', 99.00, 1, 99.00),
(13, 11, 3, 5,  '手冲便携咖啡机', '原木色', '/images/products/p3.jpg', 259.00, 1, 259.00),
(14, 12, 2, 4,  '极光智能手表 S2', '冰川银', '/images/products/p2.jpg', 699.00, 1, 699.00),
(15, 13, 9, 14, '氨基酸洁面慕斯', '温和型', '/images/products/p9.jpg', 89.00, 3, 267.00),
(16, 14, 8, 13, '复古蓝牙音箱', '胡桃木', '/images/products/p8.jpg', 299.00, 1, 299.00),
(17, 15, 6, 10, '青轴机械键盘 87 键', '深空灰', '/images/products/p6.jpg', 459.00, 1, 459.00),
(18, 16, 2, 3,  '极光智能手表 S2', '曜石黑', '/images/products/p2.jpg', 699.00, 1, 699.00),
(19, 17, 5, 8,  '白桃乌龙香薰礼盒', '白桃乌龙', '/images/products/p5.jpg', 129.00, 2, 258.00),
(20, 18, 6, 9,  '青轴机械键盘 87 键', '奶油白', '/images/products/p6.jpg', 459.00, 1, 459.00),
(21, 19, 4, 6,  '轻旅极简双肩包', '浅雾灰', '/images/products/p4.jpg', 329.00, 1, 329.00),
(22, 20, 1, 1,  '云感降噪耳机 Pro', '曜石黑', '/images/products/p1.jpg', 399.00, 1, 399.00);