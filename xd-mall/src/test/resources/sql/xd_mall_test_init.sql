-- ============================================================================
-- “饷店”电商系统 数据库初始化脚本  xd_mall_init.sql
-- 依据：实验五《电商系统需求提取与API设计》的存储点与核心属性、实验四功能模块
-- 环境：MySQL 8.0  引擎：InnoDB  字符集：utf8mb4
-- 约定：金额单位为“分”（与实验五 API 一致）；状态字段存接口中的英文状态码
-- 内容：1 建库  2 建表（18 张）  3 测试数据  4 常用业务 SQL
-- 说明：建表顺序按外键依赖排列，被引用的表在前；删表顺序相反
-- ============================================================================

CREATE DATABASE IF NOT EXISTS xd_mall_test
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;
USE xd_mall_test;

-- ---------------------------- 1. 删表（反向顺序） ----------------------------
DROP TABLE IF EXISTS t_evaluation;
DROP TABLE IF EXISTS t_notification;
DROP TABLE IF EXISTS t_return_logistics;
DROP TABLE IF EXISTS t_after_sale;
DROP TABLE IF EXISTS t_inventory_lock;
DROP TABLE IF EXISTS t_payment;
DROP TABLE IF EXISTS t_order_item;
DROP TABLE IF EXISTS t_order;
DROP TABLE IF EXISTS t_cart_item;
DROP TABLE IF EXISTS t_cart;
DROP TABLE IF EXISTS t_product_audit;
DROP TABLE IF EXISTS t_product_image;
DROP TABLE IF EXISTS t_sku;
DROP TABLE IF EXISTS t_product;
DROP TABLE IF EXISTS t_brand;
DROP TABLE IF EXISTS t_category;
DROP TABLE IF EXISTS t_address;
DROP TABLE IF EXISTS t_user;

-- ---------------------------- 2. 建表 ----------------------------

-- 2.1 用户表（买家 / 卖家）
CREATE TABLE t_user (
    user_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    phone       VARCHAR(20) NOT NULL COMMENT '手机号',
    nickname    VARCHAR(64) NOT NULL COMMENT '昵称',
    role        VARCHAR(16) NOT NULL COMMENT '角色:BUYER买家 SELLER卖家',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态:1正常 0禁用',
    openid      VARCHAR(64) DEFAULT NULL COMMENT '微信openid',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_phone (phone),
    UNIQUE KEY uk_openid (openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2.2 收货地址表
CREATE TABLE t_address (
    address_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    user_id     BIGINT       NOT NULL COMMENT '所属用户ID',
    receiver    VARCHAR(32)  NOT NULL COMMENT '收件人',
    phone       VARCHAR(20)  NOT NULL COMMENT '收件人手机号',
    province    VARCHAR(32)  NOT NULL COMMENT '省',
    city        VARCHAR(32)  NOT NULL COMMENT '市',
    district    VARCHAR(32)  NOT NULL COMMENT '区/县',
    detail      VARCHAR(128) NOT NULL COMMENT '详细地址',
    is_default  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认:1是 0否',
    PRIMARY KEY (address_id),
    KEY idx_user (user_id),
    CONSTRAINT fk_address_user FOREIGN KEY (user_id) REFERENCES t_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址表';

-- 2.3 商品分类表
CREATE TABLE t_category (
    category_id BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    name        VARCHAR(64) NOT NULL COMMENT '分类名称',
    parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '父分类ID,0表示一级分类',
    sort        INT         NOT NULL DEFAULT 0 COMMENT '排序值',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态:1启用 0停用',
    PRIMARY KEY (category_id),
    KEY idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- 2.4 品牌表
CREATE TABLE t_brand (
    brand_id BIGINT       NOT NULL AUTO_INCREMENT COMMENT '品牌ID',
    name     VARCHAR(64)  NOT NULL COMMENT '品牌名称',
    logo     VARCHAR(255) DEFAULT NULL COMMENT '品牌Logo地址',
    status   TINYINT      NOT NULL DEFAULT 1 COMMENT '状态:1启用 0停用',
    PRIMARY KEY (brand_id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='品牌表';

-- 2.5 商品表
CREATE TABLE t_product (
    product_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    seller_id    BIGINT       NOT NULL COMMENT '卖家ID',
    title        VARCHAR(128) NOT NULL COMMENT '商品标题',
    category_id  BIGINT       NOT NULL COMMENT '分类ID',
    brand_id     BIGINT       DEFAULT NULL COMMENT '品牌ID',
    main_image   VARCHAR(255) NOT NULL COMMENT '主图地址',
    detail       TEXT         COMMENT '图文详情',
    price        INT          NOT NULL COMMENT '展示价(分)',
    total_stock  INT          NOT NULL DEFAULT 0 COMMENT '总库存(各SKU之和)',
    status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
                 COMMENT '状态:DRAFT草稿 PENDING_AUDIT待审核 ON_SHELF已上架 OFF_SHELF已下架',
    audit_status VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                 COMMENT '审核状态:PENDING待审核 APPROVED通过 REJECTED驳回',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (product_id),
    KEY idx_seller (seller_id),
    KEY idx_category_status (category_id, status),
    KEY idx_brand (brand_id),
    CONSTRAINT fk_product_seller FOREIGN KEY (seller_id) REFERENCES t_user (user_id),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES t_category (category_id),
    CONSTRAINT fk_product_brand FOREIGN KEY (brand_id) REFERENCES t_brand (brand_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 2.6 商品SKU表
CREATE TABLE t_sku (
    sku_id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT 'SKU ID',
    product_id      BIGINT      NOT NULL COMMENT '商品ID',
    color           VARCHAR(32) DEFAULT NULL COMMENT '颜色',
    size            VARCHAR(32) DEFAULT NULL COMMENT '尺码',
    specs           JSON        NOT NULL COMMENT '规格JSON',
    price           INT         NOT NULL COMMENT '价格(分)',
    available_stock INT         NOT NULL DEFAULT 0 COMMENT '可售库存',
    locked_stock    INT         NOT NULL DEFAULT 0 COMMENT '锁定库存',
    status          TINYINT     NOT NULL DEFAULT 1 COMMENT '状态:1有效 0停用',
    PRIMARY KEY (sku_id),
    KEY idx_product (product_id),
    CONSTRAINT fk_sku_product FOREIGN KEY (product_id) REFERENCES t_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SKU表';

-- 2.7 商品图片表
CREATE TABLE t_product_image (
    image_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    product_id BIGINT       NOT NULL COMMENT '商品ID',
    url        VARCHAR(255) NOT NULL COMMENT '图片URL',
    type       TINYINT      NOT NULL COMMENT '类型:1主图 2详情图',
    sort       INT          NOT NULL DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (image_id),
    KEY idx_product (product_id),
    CONSTRAINT fk_image_product FOREIGN KEY (product_id) REFERENCES t_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表';

-- 2.8 商品审核记录表
CREATE TABLE t_product_audit (
    audit_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '审核ID',
    product_id   BIGINT       NOT NULL COMMENT '商品ID',
    audit_status VARCHAR(20)  NOT NULL COMMENT '审核状态:PENDING/APPROVED/REJECTED',
    audit_reason VARCHAR(255) DEFAULT NULL COMMENT '审核意见(驳回原因)',
    auditor      VARCHAR(32)  DEFAULT NULL COMMENT '审核人',
    audit_time   DATETIME     DEFAULT NULL COMMENT '审核时间',
    PRIMARY KEY (audit_id),
    KEY idx_product (product_id),
    CONSTRAINT fk_audit_product FOREIGN KEY (product_id) REFERENCES t_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品审核记录表';

-- 2.9 购物车表
CREATE TABLE t_cart (
    cart_id    BIGINT   NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
    user_id    BIGINT   NOT NULL COMMENT '用户ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (cart_id),
    UNIQUE KEY uk_user (user_id),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES t_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 2.10 购物车项表
CREATE TABLE t_cart_item (
    cart_item_id BIGINT      NOT NULL AUTO_INCREMENT COMMENT '购物车项ID',
    cart_id      BIGINT      NOT NULL COMMENT '购物车ID',
    sku_id       BIGINT      NOT NULL COMMENT 'SKU ID',
    quantity     INT         NOT NULL DEFAULT 1 COMMENT '数量',
    selected     TINYINT     NOT NULL DEFAULT 1 COMMENT '是否选中:1是 0否',
    status       VARCHAR(16) NOT NULL DEFAULT 'VALID' COMMENT '状态:VALID有效 ORDERED已下单 DELETED已删除',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加购时间',
    PRIMARY KEY (cart_item_id),
    KEY idx_cart (cart_id),
    KEY idx_sku (sku_id),
    CONSTRAINT fk_cart_item_cart FOREIGN KEY (cart_id) REFERENCES t_cart (cart_id),
    CONSTRAINT fk_cart_item_sku FOREIGN KEY (sku_id) REFERENCES t_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车项表';

-- 2.11 订单表
CREATE TABLE t_order (
    order_id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    order_no         VARCHAR(32) NOT NULL COMMENT '订单号',
    buyer_id         BIGINT      NOT NULL COMMENT '买家ID',
    seller_id        BIGINT      NOT NULL COMMENT '卖家ID',
    total_amount     INT         NOT NULL COMMENT '总金额(分)',
    pay_amount       INT         NOT NULL COMMENT '应付金额(分)',
    status           VARCHAR(20) NOT NULL DEFAULT 'WAIT_PAY'
                     COMMENT '状态:WAIT_PAY待支付 PAID已支付 CANCELLED已取消 COMPLETED已完成 REFUNDED已退款',
    address_snapshot JSON        NOT NULL COMMENT '收货地址快照',
    pay_deadline     DATETIME    NOT NULL COMMENT '支付截止时间(下单后30分钟)',
    idempotency_key  VARCHAR(64) NOT NULL COMMENT '幂等键(请求头Idempotency-Key)',
    created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (order_id),
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_idempotency_key (idempotency_key),
    KEY idx_buyer_status (buyer_id, status),
    KEY idx_seller_status (seller_id, status),
    CONSTRAINT fk_order_buyer FOREIGN KEY (buyer_id) REFERENCES t_user (user_id),
    CONSTRAINT fk_order_seller FOREIGN KEY (seller_id) REFERENCES t_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 2.12 订单明细表
CREATE TABLE t_order_item (
    item_id          BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    order_id         BIGINT NOT NULL COMMENT '订单ID',
    sku_id           BIGINT NOT NULL COMMENT 'SKU ID',
    product_snapshot JSON   NOT NULL COMMENT '商品快照(标题/规格/主图)',
    quantity         INT    NOT NULL COMMENT '数量',
    price            INT    NOT NULL COMMENT '单价(分)',
    amount           INT    NOT NULL COMMENT '小计金额(分)',
    PRIMARY KEY (item_id),
    KEY idx_order (order_id),
    KEY idx_sku (sku_id),
    CONSTRAINT fk_item_order FOREIGN KEY (order_id) REFERENCES t_order (order_id),
    CONSTRAINT fk_item_sku FOREIGN KEY (sku_id) REFERENCES t_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 2.13 支付记录表
CREATE TABLE t_payment (
    payment_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '支付ID',
    order_id       BIGINT      NOT NULL COMMENT '订单ID',
    channel        VARCHAR(16) NOT NULL DEFAULT 'WECHAT' COMMENT '支付渠道:WECHAT微信支付',
    transaction_id VARCHAR(64) DEFAULT NULL COMMENT '微信交易号',
    amount         INT         NOT NULL COMMENT '金额(分)',
    status         VARCHAR(16) NOT NULL DEFAULT 'INIT' COMMENT '状态:INIT待支付 SUCCESS成功 CLOSED已关闭 REFUNDED已退款',
    paid_at        DATETIME    DEFAULT NULL COMMENT '支付/退款时间',
    callback_raw   TEXT        COMMENT '回调原文(验签与对账留证)',
    PRIMARY KEY (payment_id),
    UNIQUE KEY uk_transaction_id (transaction_id),
    KEY idx_order (order_id),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES t_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- 2.14 库存锁定记录表
CREATE TABLE t_inventory_lock (
    lock_id    BIGINT      NOT NULL AUTO_INCREMENT COMMENT '锁定ID',
    order_id   BIGINT      NOT NULL COMMENT '订单ID',
    sku_id     BIGINT      NOT NULL COMMENT 'SKU ID',
    quantity   INT         NOT NULL COMMENT '锁定数量',
    status     VARCHAR(16) NOT NULL DEFAULT 'LOCKED' COMMENT '状态:LOCKED锁定 DEDUCTED已扣减 RELEASED已释放',
    expire_at  DATETIME    NOT NULL COMMENT '过期时间(与支付截止时间一致)',
    PRIMARY KEY (lock_id),
    KEY idx_order (order_id),
    KEY idx_sku (sku_id),
    CONSTRAINT fk_lock_order FOREIGN KEY (order_id) REFERENCES t_order (order_id),
    CONSTRAINT fk_lock_sku FOREIGN KEY (sku_id) REFERENCES t_sku (sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存锁定记录表';

-- 2.15 售后单表
CREATE TABLE t_after_sale (
    after_sale_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '售后ID',
    order_id       BIGINT       NOT NULL COMMENT '订单ID',
    order_item_id  BIGINT       NOT NULL COMMENT '订单明细ID',
    buyer_id       BIGINT       NOT NULL COMMENT '买家ID',
    seller_id      BIGINT       NOT NULL COMMENT '卖家ID',
    type           VARCHAR(20)  NOT NULL COMMENT '类型:REFUND_ONLY仅退款 RETURN_REFUND退货退款',
    reason         VARCHAR(255) NOT NULL COMMENT '申请原因',
    evidence_images JSON        DEFAULT NULL COMMENT '凭证图片URL列表',
    status         VARCHAR(24)  NOT NULL DEFAULT 'APPLYING'
                   COMMENT '状态:APPLYING申请中 WAIT_BUYER_SHIP待寄回 WAIT_SELLER_RECEIVE待收货 REFUNDED退款完成 REJECTED驳回',
    reject_reason  VARCHAR(255) DEFAULT NULL COMMENT '驳回原因',
    apply_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    deadline       DATETIME     NOT NULL COMMENT '售后期限(签收后15天)',
    PRIMARY KEY (after_sale_id),
    KEY idx_order (order_id),
    KEY idx_item (order_item_id),
    KEY idx_seller_status (seller_id, status),
    KEY idx_buyer (buyer_id),
    CONSTRAINT fk_after_sale_order FOREIGN KEY (order_id) REFERENCES t_order (order_id),
    CONSTRAINT fk_after_sale_item FOREIGN KEY (order_item_id) REFERENCES t_order_item (item_id),
    CONSTRAINT fk_after_sale_buyer FOREIGN KEY (buyer_id) REFERENCES t_user (user_id),
    CONSTRAINT fk_after_sale_seller FOREIGN KEY (seller_id) REFERENCES t_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后单表';

-- 2.16 退货物流表
CREATE TABLE t_return_logistics (
    logistics_id  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '物流ID',
    after_sale_id BIGINT      NOT NULL COMMENT '售后ID',
    company       VARCHAR(32) NOT NULL COMMENT '物流公司',
    tracking_no   VARCHAR(32) NOT NULL COMMENT '物流单号',
    ship_time     DATETIME    NOT NULL COMMENT '寄回时间',
    PRIMARY KEY (logistics_id),
    UNIQUE KEY uk_after_sale (after_sale_id),
    CONSTRAINT fk_logistics_after_sale FOREIGN KEY (after_sale_id) REFERENCES t_after_sale (after_sale_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退货物流表';

-- 2.17 通知表
CREATE TABLE t_notification (
    notification_id BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    user_id         BIGINT       NOT NULL COMMENT '接收用户ID',
    type            VARCHAR(32)  NOT NULL COMMENT '类型:PAY_SUCCESS/ORDER_TIMEOUT_CANCEL/AFTER_SALE_APPLY/REFUND_SUCCESS等',
    title           VARCHAR(64)  NOT NULL COMMENT '标题',
    content         VARCHAR(255) NOT NULL COMMENT '内容',
    is_read         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读:1是 0否',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (notification_id),
    KEY idx_user_read (user_id, is_read),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES t_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';

-- 2.18 评价表（对应实验四“评价管理”模块）
CREATE TABLE t_evaluation (
    evaluation_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    order_item_id  BIGINT       NOT NULL COMMENT '订单明细ID',
    score          TINYINT      NOT NULL COMMENT '评分:1~5',
    content        VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    images         JSON         DEFAULT NULL COMMENT '晒图URL列表',
    is_anonymous   TINYINT      NOT NULL DEFAULT 0 COMMENT '是否匿名:1是 0否',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (evaluation_id),
    UNIQUE KEY uk_order_item (order_item_id),
    CONSTRAINT fk_evaluation_item FOREIGN KEY (order_item_id) REFERENCES t_order_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- ---------------------------- 3. 测试数据 ----------------------------

INSERT INTO t_user (user_id, phone, nickname, role, status, openid, created_at) VALUES
(1, '13800000001', '张女士', 'BUYER',  1, 'oXD_zhang_001', '2026-11-01 09:00:00'),
(2, '13900000002', '李老板', 'SELLER', 1, 'oXD_li_002',    '2026-11-02 10:00:00'),
(3, '13700000003', '王先生', 'BUYER',  1, 'oXD_wang_003',  '2026-11-05 14:20:00'),
(4, '13600000004', '陈店主', 'SELLER', 1, 'oXD_chen_004',  '2026-11-08 11:00:00'),
(5, '13500000005', '赵小满', 'BUYER',  0, 'oXD_zhao_005',  '2026-11-12 16:30:00');

INSERT INTO t_address (address_id, user_id, receiver, phone, province, city, district, detail, is_default) VALUES
(1, 1, '张女士', '13800000001', '河南省', '开封市', '龙亭区', '明伦街85号',      1),
(2, 1, '张女士', '13800000001', '河南省', '郑州市', '金水区', '花园路100号',     0),
(3, 3, '王先生', '13700000003', '江苏省', '南京市', '玄武区', '中山路18号',      1),
(4, 2, '李老板', '13900000002', '广东省', '广州市', '白云区', '机场路66号',      1);

INSERT INTO t_category (category_id, name, parent_id, sort, status) VALUES
(1, '女装',     0, 1, 1),
(2, '连衣裙',   1, 1, 1),
(3, '数码',     0, 2, 1),
(4, '蓝牙耳机', 3, 1, 1),
(5, '针织衫',   1, 2, 1);

INSERT INTO t_brand (brand_id, name, logo, status) VALUES
(1, '秋水伊人', '/img/brand/1.png', 1),
(2, '漫步者',   '/img/brand/2.png', 1),
(3, '南极人',   '/img/brand/3.png', 1),
(4, '停用品牌', '/img/brand/4.png', 0);

INSERT INTO t_product (product_id, seller_id, title, category_id, brand_id, main_image, detail, price, total_stock, status, audit_status, created_at) VALUES
(1, 2, '秋季长袖连衣裙',     2, 1, '/img/p1-main.jpg', '针织混纺面料，收腰设计', 29900, 35,  'ON_SHELF',      'APPROVED', '2026-11-20 10:00:00'),
(2, 2, '蓝牙耳机',           4, 2, '/img/p2-main.jpg', '蓝牙5.3，续航24小时',    19900, 199, 'ON_SHELF',      'APPROVED', '2026-11-22 09:30:00'),
(3, 2, '针织开衫',           5, 1, '/img/p3-main.jpg', '柔软亲肤，秋季百搭',     15900, 59,  'ON_SHELF',      'APPROVED', '2026-11-25 15:10:00'),
(4, 4, '冰丝防晒衣',         1, 3, '/img/p4-main.jpg', 'UPF50+，透气速干',       8900,  39,  'ON_SHELF',      'APPROVED', '2026-11-26 11:00:00'),
(5, 2, '全球第一保暖内衣',   1, 1, '/img/p5-main.jpg', '加绒加厚',               9900,  0,   'DRAFT',         'REJECTED', '2026-11-28 14:00:00'),
(6, 4, '加绒加厚卫衣',       1, 3, '/img/p6-main.jpg', '冬季加绒',               12900, 20,  'OFF_SHELF',     'APPROVED', '2026-11-29 10:00:00'),
(7, 4, '新款雪地靴',         1, 3, '/img/p7-main.jpg', '加厚保暖',               19900, 0,   'PENDING_AUDIT', 'PENDING',  '2026-12-16 10:30:00');

INSERT INTO t_sku (sku_id, product_id, color, size, specs, price, available_stock, locked_stock, status) VALUES
(1, 1, '米白色', 'M',   '{"颜色":"米白色","尺码":"M"}',   29900, 20,  0, 1),
(2, 1, '米白色', 'L',   '{"颜色":"米白色","尺码":"L"}',   29900, 15,  0, 1),
(3, 1, '藏青色', 'M',   '{"颜色":"藏青色","尺码":"M"}',   29900, 0,   0, 1),
(4, 2, '黑色',   '均码','{"颜色":"黑色","尺码":"均码"}',  19900, 99,  0, 1),
(5, 2, '白色',   '均码','{"颜色":"白色","尺码":"均码"}',  19900, 100, 0, 1),
(6, 3, '燕麦色', 'S',   '{"颜色":"燕麦色","尺码":"S"}',   15900, 30,  0, 1),
(7, 3, '燕麦色', 'M',   '{"颜色":"燕麦色","尺码":"M"}',   15900, 28,  1, 1),
(8, 4, '冰灰色', 'M',   '{"颜色":"冰灰色","尺码":"M"}',   8900,  39,  0, 1),
(9, 6, '黑色',   'M',   '{"颜色":"黑色","尺码":"M"}',     12900, 20,  0, 0);

INSERT INTO t_product_image (image_id, product_id, url, type, sort) VALUES
(1, 1, '/img/p1-main.jpg',    1, 1),
(2, 1, '/img/p1-detail1.jpg', 2, 1),
(3, 1, '/img/p1-detail2.jpg', 2, 2),
(4, 2, '/img/p2-main.jpg',    1, 1),
(5, 2, '/img/p2-detail1.jpg', 2, 1),
(6, 3, '/img/p3-main.jpg',    1, 1);

INSERT INTO t_product_audit (audit_id, product_id, audit_status, audit_reason, auditor, audit_time) VALUES
(1, 2, 'APPROVED', NULL, '王审核', '2026-11-22 10:05:00'),
(2, 1, 'APPROVED', NULL, '王审核', '2026-11-20 10:40:00'),
(3, 5, 'REJECTED', '标题含“全球第一”等违规用语，请修改后重新提交', '王审核', '2026-11-28 15:20:00'),
(4, 4, 'APPROVED', NULL, '王审核', '2026-11-26 11:30:00'),
(5, 7, 'PENDING',  NULL, NULL,     NULL),
(6, 6, 'APPROVED', NULL, '王审核', '2026-11-29 11:00:00');

INSERT INTO t_cart (cart_id, user_id, created_at) VALUES
(1, 1, '2026-11-10 09:00:00'),
(2, 3, '2026-11-12 10:00:00'),
(3, 5, '2026-11-15 12:00:00');

INSERT INTO t_cart_item (cart_item_id, cart_id, sku_id, quantity, selected, status, created_at) VALUES
(1, 1, 1, 1, 1, 'VALID',   '2026-12-10 08:30:00'),
(2, 1, 6, 1, 1, 'VALID',   '2026-12-10 08:31:00'),
(3, 1, 3, 1, 0, 'VALID',   '2026-12-10 08:35:00'),
(4, 2, 4, 1, 1, 'ORDERED', '2026-12-05 10:10:00'),
(5, 1, 2, 1, 0, 'DELETED', '2026-12-09 19:00:00'),
(6, 3, 5, 1, 1, 'VALID',   '2026-12-12 09:00:00');

INSERT INTO t_order (order_id, order_no, buyer_id, seller_id, total_amount, pay_amount, status, address_snapshot, pay_deadline, idempotency_key, created_at) VALUES
(1, 'XD202611300001', 1, 2, 45800, 45800, 'COMPLETED',
 '{"receiver":"张女士","phone":"13800000001","detail":"河南省开封市龙亭区明伦街85号"}',
 '2026-11-30 20:30:00', 'req-7f3a0001', '2026-11-30 20:00:00'),
(2, 'XD202612050002', 3, 2, 19900, 19900, 'REFUNDED',
 '{"receiver":"王先生","phone":"13700000003","detail":"江苏省南京市玄武区中山路18号"}',
 '2026-12-05 10:40:00', 'req-7f3a0002', '2026-12-05 10:10:00'),
(3, 'XD202612100003', 1, 2, 29900, 29900, 'PAID',
 '{"receiver":"张女士","phone":"13800000001","detail":"河南省郑州市金水区花园路100号"}',
 '2026-12-10 21:30:00', 'req-7f3a0003', '2026-12-10 21:00:00'),
(4, 'XD202612170004', 1, 2, 15900, 15900, 'WAIT_PAY',
 '{"receiver":"张女士","phone":"13800000001","detail":"河南省开封市龙亭区明伦街85号"}',
 '2026-12-17 10:15:00', 'req-7f3a0004', '2026-12-17 09:45:00'),
(5, 'XD202612110005', 3, 4, 8900, 8900, 'CANCELLED',
 '{"receiver":"王先生","phone":"13700000003","detail":"江苏省南京市玄武区中山路18号"}',
 '2026-12-11 16:40:00', 'req-7f3a0005', '2026-12-11 16:10:00'),
(6, 'XD202612060006', 3, 4, 8900, 8900, 'COMPLETED',
 '{"receiver":"王先生","phone":"13700000003","detail":"江苏省南京市玄武区中山路18号"}',
 '2026-12-06 15:10:00', 'req-7f3a0006', '2026-12-06 14:40:00');

INSERT INTO t_order_item (item_id, order_id, sku_id, product_snapshot, quantity, price, amount) VALUES
(1, 1, 1, '{"title":"秋季长袖连衣裙","specs":{"颜色":"米白色","尺码":"M"},"mainImage":"/img/p1-main.jpg"}', 1, 29900, 29900),
(2, 1, 6, '{"title":"针织开衫","specs":{"颜色":"燕麦色","尺码":"S"},"mainImage":"/img/p3-main.jpg"}', 1, 15900, 15900),
(3, 2, 4, '{"title":"蓝牙耳机","specs":{"颜色":"黑色","尺码":"均码"},"mainImage":"/img/p2-main.jpg"}', 1, 19900, 19900),
(4, 3, 2, '{"title":"秋季长袖连衣裙","specs":{"颜色":"米白色","尺码":"L"},"mainImage":"/img/p1-main.jpg"}', 1, 29900, 29900),
(5, 4, 7, '{"title":"针织开衫","specs":{"颜色":"燕麦色","尺码":"M"},"mainImage":"/img/p3-main.jpg"}', 1, 15900, 15900),
(6, 5, 8, '{"title":"冰丝防晒衣","specs":{"颜色":"冰灰色","尺码":"M"},"mainImage":"/img/p4-main.jpg"}', 1, 8900, 8900),
(7, 6, 8, '{"title":"冰丝防晒衣","specs":{"颜色":"冰灰色","尺码":"M"},"mainImage":"/img/p4-main.jpg"}', 1, 8900, 8900);

INSERT INTO t_payment (payment_id, order_id, channel, transaction_id, amount, status, paid_at, callback_raw) VALUES
(1, 1, 'WECHAT', '4200002511202611300001', 45800, 'SUCCESS',  '2026-11-30 20:01:12', '{"trade_state":"SUCCESS","amount":45800}'),
(2, 2, 'WECHAT', '4200002511202612050002', 19900, 'SUCCESS',  '2026-12-05 10:10:45', '{"trade_state":"SUCCESS","amount":19900}'),
(3, 3, 'WECHAT', '4200002511202612100003', 29900, 'SUCCESS',  '2026-12-10 21:01:20', '{"trade_state":"SUCCESS","amount":29900}'),
(4, 4, 'WECHAT', NULL,                      15900, 'INIT',     NULL,                  NULL),
(5, 5, 'WECHAT', NULL,                      8900,  'CLOSED',   NULL,                  NULL),
(6, 2, 'WECHAT', '5030202512202612090006', 19900, 'REFUNDED', '2026-12-09 16:40:00', '{"refund_status":"SUCCESS","amount":19900}');

INSERT INTO t_inventory_lock (lock_id, order_id, sku_id, quantity, status, expire_at) VALUES
(1, 1, 1, 1, 'DEDUCTED', '2026-11-30 20:30:00'),
(2, 1, 6, 1, 'DEDUCTED', '2026-11-30 20:30:00'),
(3, 2, 4, 1, 'DEDUCTED', '2026-12-05 10:40:00'),
(4, 3, 2, 1, 'DEDUCTED', '2026-12-10 21:30:00'),
(5, 4, 7, 1, 'LOCKED',   '2026-12-17 10:15:00'),
(6, 5, 8, 1, 'RELEASED', '2026-12-11 16:40:00'),
(7, 6, 8, 1, 'DEDUCTED', '2026-12-06 15:10:00');

INSERT INTO t_after_sale (after_sale_id, order_id, order_item_id, buyer_id, seller_id, type, reason, evidence_images, status, reject_reason, apply_time, deadline) VALUES
(1, 2, 3, 3, 2, 'RETURN_REFUND', '左耳无声',       '["/img/evidence/1.jpg"]', 'REFUNDED',              NULL, '2026-12-08 10:15:00', '2026-12-20 23:59:59'),
(2, 1, 1, 1, 2, 'RETURN_REFUND', '尺码偏大',       '["/img/evidence/2.jpg"]', 'WAIT_SELLER_RECEIVE',   NULL, '2026-12-14 09:20:00', '2026-12-15 23:59:59'),
(3, 1, 2, 1, 2, 'RETURN_REFUND', '颜色与图片不符', NULL,                      'WAIT_BUYER_SHIP',       NULL, '2026-12-15 14:00:00', '2026-12-15 23:59:59'),
(4, 3, 4, 1, 2, 'REFUND_ONLY',   '不想要了',       NULL,                      'APPLYING',              NULL, '2026-12-16 11:30:00', '2026-12-25 23:59:59'),
(5, 1, 1, 1, 2, 'RETURN_REFUND', '质量问题',       NULL,                      'REJECTED', '订单签收已超过15天，超出平台售后期限', '2026-12-16 09:00:00', '2026-12-15 23:59:59');

INSERT INTO t_return_logistics (logistics_id, after_sale_id, company, tracking_no, ship_time) VALUES
(1, 1, '顺丰', 'SF123456789',  '2026-12-09 15:00:00'),
(2, 2, '中通', 'ZT8899001122', '2026-12-15 10:00:00');

INSERT INTO t_notification (notification_id, user_id, type, title, content, is_read, created_at) VALUES
(1, 1, 'PAY_SUCCESS',           '支付成功',       '订单 XD202611300001 已支付成功',               1, '2026-11-30 20:01:15'),
(2, 1, 'PAY_SUCCESS',           '支付成功',       '订单 XD202612100003 已支付成功',               1, '2026-12-10 21:01:25'),
(3, 2, 'AFTER_SALE_APPLY',      '新的售后申请',   '订单 XD202612050002 买家申请退货退款',         1, '2026-12-08 10:15:05'),
(4, 3, 'REFUND_SUCCESS',        '退款成功',       '¥199.00 已原路退回',                           1, '2026-12-09 16:40:05'),
(5, 3, 'ORDER_TIMEOUT_CANCEL',  '订单已超时取消', '订单 XD202612110005 超时未支付已自动取消，库存已释放', 0, '2026-12-11 16:40:05');

INSERT INTO t_evaluation (evaluation_id, order_item_id, score, content, images, is_anonymous, created_at) VALUES
(1, 1, 5, '裙子版型很好，面料也舒服',       '["/img/eval/1.jpg"]', 0, '2026-12-03 10:00:00'),
(2, 2, 4, '开衫很软，就是发货稍慢',         NULL,                  0, '2026-12-03 10:05:00'),
(3, 7, 5, '防晒衣很透气，做工不错',         NULL,                  1, '2026-12-10 09:00:00');

-- ---------------------------- 4. 常用业务 SQL ----------------------------

-- 4.1 查询：订单详情（订单主表 + 明细）
SELECT o.order_id, o.order_no, o.status, o.pay_amount, o.address_snapshot, o.created_at,
       i.item_id, i.sku_id, i.product_snapshot, i.quantity, i.price, i.amount
FROM t_order o
LEFT JOIN t_order_item i ON i.order_id = o.order_id
WHERE o.order_id = 4;

-- 4.2 查询：买家订单列表（按状态分页）
SELECT order_id, order_no, status, pay_amount, created_at
FROM t_order
WHERE buyer_id = 1 AND status = 'WAIT_PAY'
ORDER BY created_at DESC
LIMIT 0, 10;

-- 4.3 查询：商品搜索（关键词 + 分类 + 在售）
SELECT product_id, title, price, main_image
FROM t_product
WHERE status = 'ON_SHELF' AND category_id = 2 AND title LIKE '%连衣裙%'
ORDER BY created_at DESC;

-- 4.4 查询：卖家待处理售后单
SELECT a.after_sale_id, a.order_id, a.type, a.reason, a.status, a.apply_time
FROM t_after_sale a
WHERE a.seller_id = 2 AND a.status IN ('APPLYING', 'WAIT_SELLER_RECEIVE')
ORDER BY a.apply_time;

-- 4.5 插入：提交订单（主表 + 明细 + 库存锁定记录）
INSERT INTO t_order (order_no, buyer_id, seller_id, total_amount, pay_amount, status,
                     address_snapshot, pay_deadline, idempotency_key)
VALUES ('XD202612170007', 1, 2, 45800, 45800, 'WAIT_PAY',
        '{"receiver":"张女士","phone":"13800000001","detail":"河南省开封市龙亭区明伦街85号"}',
        DATE_ADD(NOW(), INTERVAL 30 MINUTE), 'req-7f3a0007');

-- 4.6 更新：锁定库存（可售库存足够才更新，影响行数为 0 表示库存不足）
UPDATE t_sku
SET available_stock = available_stock - 1, locked_stock = locked_stock + 1
WHERE sku_id = 7 AND available_stock >= 1;

-- 4.7 更新：支付回调，仅待支付订单可改为已支付（重复回调影响行数为 0）
UPDATE t_order SET status = 'PAID' WHERE order_id = 4 AND status = 'WAIT_PAY';

-- 4.8 更新：超时未支付订单取消，并释放库存锁定记录
UPDATE t_order SET status = 'CANCELLED'
WHERE status = 'WAIT_PAY' AND pay_deadline < NOW();

UPDATE t_sku s
JOIN t_inventory_lock l ON l.sku_id = s.sku_id
SET s.locked_stock = s.locked_stock - l.quantity,
    s.available_stock = s.available_stock + l.quantity,
    l.status = 'RELEASED'
WHERE l.order_id = 5 AND l.status = 'LOCKED';

-- 4.9 删除：删除购物车项（逻辑删除）
UPDATE t_cart_item SET status = 'DELETED' WHERE cart_item_id = 5 AND cart_id = 1;