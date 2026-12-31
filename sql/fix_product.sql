-- 补建缺失的 product 表（init.sql 中该 CREATE TABLE 执行失败，导致 16/17）
-- 用法：在 mysql> 提示符下执行 source D:/work/Uml/fruit/sql/fix_product.sql
USE fruit_trade_db;

DROP TABLE IF EXISTS product;
CREATE TABLE product (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '商品ID',
  merchant_id BIGINT UNSIGNED NOT NULL COMMENT '商家ID',
  category_id BIGINT UNSIGNED NOT NULL COMMENT '分类ID',
  name VARCHAR(128) NOT NULL COMMENT '商品名称',
  subtitle VARCHAR(255) DEFAULT NULL COMMENT '副标题',
  description TEXT COMMENT '详情',
  price DECIMAL(10,2) NOT NULL COMMENT '售价',
  original_price DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
  unit VARCHAR(20) NOT NULL DEFAULT '斤' COMMENT '单位',
  spec VARCHAR(64) DEFAULT NULL COMMENT '规格',
  origin VARCHAR(128) DEFAULT NULL COMMENT '产地',
  shelf_life_days INT NOT NULL DEFAULT 7 COMMENT '保质期天数',
  production_date DATE DEFAULT NULL COMMENT '批次生产日期',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0下架1上架',
  sales_count INT NOT NULL DEFAULT 0 COMMENT '累计销量',
  view_count INT NOT NULL DEFAULT 0 COMMENT '浏览量',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_merchant (merchant_id),
  KEY idx_category (category_id),
  KEY idx_status (status),
  KEY idx_sales (sales_count),
  KEY idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品表';

INSERT INTO product (id, merchant_id, category_id, name, subtitle, description, price, original_price, unit, spec, origin, shelf_life_days, production_date, status, sales_count, view_count) VALUES
 (101, 1, 1, '赣南脐橙',   '酸甜多汁，产地直发', '江西赣州优质脐橙，果肉饱满。', 19.90, 25.00, '斤', '5斤装',  '江西赣州',   15, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 1, 1200, 3200),
 (102, 1, 1, '砂糖橘',     '皮薄易剥，清甜可口', '广西砂糖橘，无渣多汁。',       12.50, 16.00, '斤', '3斤装',  '广西桂林',   10, DATE_SUB(CURDATE(), INTERVAL 8 DAY), 1, 980,  2100),
 (103, 1, 2, '红富士苹果', '脆甜多汁',           '陕西红富士，光照充足。',       9.90,  13.00, '斤', '5斤装',  '陕西渭南',   30, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 1, 1500, 4000),
 (104, 1, 2, '砀山酥梨',   '清甜润喉',           '安徽砀山酥梨，皮薄肉细。',     7.50,  10.00, '斤', '5斤装',  '安徽砀山',   20, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 1, 760,  1500),
 (105, 1, 7, '章丘大葱',   '葱白长，味道足',     '山东章丘大葱，新鲜脆嫩。',     5.80,  8.00,  '斤', '2斤装',  '山东章丘',   12, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 1, 640,  1200),
 (106, 1, 3, '云南蓝莓',   '酸甜小浆果',         '云南高原蓝莓，果粉完整。',     29.90, 39.00, '盒', '125g/盒', '云南昆明',  7,  DATE_SUB(CURDATE(), INTERVAL 6 DAY), 1, 880,  2600),
 (107, 1, 3, '智利车厘子', '进口大樱桃',         '智利进口车厘子，JJ级。',       59.90, 79.00, '斤', '2斤装',  '智利进口',   10, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 1, 520,  1800),
 (108, 1, 4, '海南芒果',   '香甜浓郁',           '海南金煌芒果，果肉厚实。',     15.80, 20.00, '斤', '5斤装',  '海南三亚',   8,  DATE_SUB(CURDATE(), INTERVAL 4 DAY), 1, 430,  1100),
 (109, 1, 5, '麒麟西瓜',   '沙甜多汁',           '山东麒麟西瓜，皮薄瓤红。',     3.50,  5.00,  '斤', '整瓜',   '山东潍坊',   14, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 1, 2100, 5000),
 (110, 1, 3, '丹东草莓',   '奶油草莓，香甜',     '辽宁丹东九九草莓。',           39.90, 52.00, '盒', '500g/盒', '辽宁丹东',   5,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), 1, 690,  2300),
 (111, 2, 1, '爱媛果冻橙', '爆汁果冻橙',         '四川爱媛38号，入口即化。',     22.80, 29.00, '斤', '5斤装',  '四川眉山',   15, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 1, 1100, 2800),
 (112, 2, 1, '沃柑',       '晚熟柑橘，清甜',     '广西沃柑，糖酸比适中。',       11.80, 15.00, '斤', '5斤装',  '广西南宁',   18, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 1, 920,  1900),
 (113, 2, 2, '阿克苏苹果', '冰糖心苹果',         '新疆阿克苏，糖心明显。',       16.50, 22.00, '斤', '5斤装',  '新疆阿克苏', 35, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 1, 1300, 3100),
 (114, 2, 2, '皇冠梨',     '酥脆清甜',           '河北皇冠梨，果面光洁。',       8.80,  12.00, '斤', '5斤装',  '河北石家庄', 25, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 1, 580,  1300),
 (115, 2, 4, '贵妃芒',     '红金芒果',           '海南贵妃芒，香甜纤维少。',     18.80, 24.00, '斤', '5斤装',  '海南三亚',   7,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), 1, 470,  1400),
 (116, 2, 6, '阳光玫瑰',   '玫瑰香味，脆甜',     '云南阳光玫瑰葡萄。',           25.80, 33.00, '斤', '2斤装',  '云南曲靖',   6,  DATE_SUB(CURDATE(), INTERVAL 5 DAY), 1, 380,  1700),
 (117, 2, 3, '美国车厘子', '进口大樱桃',         '美国西北车厘子，XL级。',       49.90, 65.00, '斤', '2斤装',  '美国进口',   12, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 1, 340,  1600),
 (118, 2, 5, '8424西瓜',   '早熟薄皮西瓜',       '江苏8424西瓜，甜度高。',       4.20,  6.00,  '斤', '整瓜',   '江苏盐城',   12, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 1, 1800, 4200),
 (119, 2, 3, '红颜草莓',   '日系草莓品种',       '江苏红颜草莓，果形端正。',     35.80, 46.00, '盒', '500g/盒', '江苏南京',   5,  DATE_SUB(CURDATE(), INTERVAL 2 DAY), 1, 410,  1200),
 (120, 2, 4, '台湾凤梨',   '无需泡盐水',         '台湾金钻凤梨，甜度高。',       13.80, 18.00, '斤', '整果',   '中国台湾',   10, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 0, 260,  900);
