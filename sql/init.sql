-- ============================================================
-- 云途房车 · 房车租赁与营地水电桩管理系统（NEW-038）
-- 数据库：new_038   字符集：utf8mb4   引擎：InnoDB
-- 表结构严格对应功能需求文档 4.3（公共表）与 4.4（业务表）；
-- 门店/营地两张表与驾照、违章表为文档功能点（驾照核验、营地桩位、违章处理）所必需的业务载体。
-- 测试数据说明：18 条租车订单的 create_time 分布在 2026-05 ~ 2026-11 六个月，
-- 图片字段全部指向 uploads/seed 下的真实本地文件，重新导入即可复现。
-- ============================================================

DROP DATABASE IF EXISTS new_038;
CREATE DATABASE new_038 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE new_038;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 1. 统一账号表（文档 4.3）
-- role_code 区分四种角色；store_id / camp_id 为角色归属扩展（门店、营地账号绑定实体）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      varchar(50)  NOT NULL COMMENT '登录账号',
  password      varchar(100) NOT NULL COMMENT 'BCrypt 密文',
  real_name     varchar(50)  DEFAULT NULL COMMENT '真实姓名',
  phone         varchar(20)  DEFAULT NULL COMMENT '手机号',
  avatar        varchar(255) DEFAULT NULL COMMENT '头像地址',
  role_code     varchar(30)  NOT NULL COMMENT '角色标识，与 sys_role.code 对应',
  store_id      bigint       DEFAULT NULL COMMENT '所属门店（STORE 角色）',
  camp_id       bigint       DEFAULT NULL COMMENT '所属营地（CAMP 角色）',
  position      varchar(50)  DEFAULT NULL COMMENT '岗位',
  status        tinyint      NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
  last_login_at datetime     DEFAULT NULL COMMENT '最后登录时间',
  create_time   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted       tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除 0 正常 1 删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_phone (phone),
  KEY idx_user_role (role_code),
  KEY idx_user_store (store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一账号表';

-- ------------------------------------------------------------
-- 2. 角色表（文档 4.3）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  code        varchar(30)  NOT NULL COMMENT '角色编码',
  name        varchar(50)  NOT NULL COMMENT '角色名称',
  permissions text         DEFAULT NULL COMMENT '权限点 JSON 数组',
  remark      varchar(255) DEFAULT NULL COMMENT '备注',
  create_time datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ------------------------------------------------------------
-- 3. 菜单表（文档 3 节：菜单管理 / 为角色分配菜单）
-- parent_id = 0 为一级分组，visible 控制侧栏显隐
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_menu;
CREATE TABLE sys_menu (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  parent_id   bigint       NOT NULL DEFAULT 0 COMMENT '父菜单，0 为根',
  name        varchar(50)  NOT NULL COMMENT '菜单名',
  path        varchar(120) DEFAULT NULL COMMENT '前端路由',
  icon        varchar(30)  DEFAULT NULL COMMENT '图标标识',
  sort        int          NOT NULL DEFAULT 0 COMMENT '排序',
  visible     tinyint      NOT NULL DEFAULT 1 COMMENT '1 显示 0 隐藏',
  create_time datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_menu_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单表';

-- ------------------------------------------------------------
-- 4. 角色-菜单关联表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_role_menu;
CREATE TABLE sys_role_menu (
  id      bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  role_id bigint NOT NULL COMMENT '角色',
  menu_id bigint NOT NULL COMMENT '菜单',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_menu (role_id, menu_id),
  KEY idx_rm_menu (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- ------------------------------------------------------------
-- 5. 文件表（文档 4.3）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_file;
CREATE TABLE sys_file (
  id           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  biz_type     varchar(30)  NOT NULL COMMENT '业务类型',
  origin_name  varchar(255) NOT NULL COMMENT '原始文件名',
  storage_path varchar(500) NOT NULL COMMENT '存储路径',
  file_size    bigint       NOT NULL COMMENT '字节数',
  mime_type    varchar(100) DEFAULT NULL COMMENT 'MIME 类型',
  uploader_id  bigint       DEFAULT NULL COMMENT '上传人',
  create_time  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (id),
  KEY idx_file_biz (biz_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件表';

-- ------------------------------------------------------------
-- 6. 公告表（文档 4.3）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_notice;
CREATE TABLE sys_notice (
  id             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  title          varchar(200) NOT NULL COMMENT '标题',
  content        text         NOT NULL COMMENT '正文',
  target_role    varchar(30)  DEFAULT NULL COMMENT '目标角色，空表示全体',
  publish_status tinyint      NOT NULL DEFAULT 0 COMMENT '0 草稿 1 已发布 2 已下线',
  publish_at     datetime     DEFAULT NULL COMMENT '发布时间',
  create_by      bigint       DEFAULT NULL COMMENT '创建人',
  create_time    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_notice_status (publish_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- ------------------------------------------------------------
-- 7. 操作日志表（文档 4.3）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_operation_log;
CREATE TABLE sys_operation_log (
  id             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  operator_id    bigint       DEFAULT NULL COMMENT '操作人',
  module         varchar(50)  NOT NULL COMMENT '模块名',
  action         varchar(100) NOT NULL COMMENT '操作描述',
  request_uri    varchar(255) NOT NULL COMMENT '请求地址',
  request_method varchar(10)  NOT NULL COMMENT '请求方法',
  params         text         DEFAULT NULL COMMENT '入参快照（脱敏）',
  ip             varchar(64)  DEFAULT NULL COMMENT '客户端 IP',
  cost_ms        int          DEFAULT NULL COMMENT '耗时毫秒',
  create_time    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (id),
  KEY idx_log_time (create_time),
  KEY idx_log_operator (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ------------------------------------------------------------
-- 8. 营地表（营地角色维护；camp_pile.camp_id 指向本表）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS camp;
CREATE TABLE camp (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        varchar(80)  NOT NULL COMMENT '营地名称',
  address     varchar(200) NOT NULL COMMENT '地址',
  contact     varchar(50)  DEFAULT NULL COMMENT '联系人',
  phone       varchar(30)  DEFAULT NULL COMMENT '联系电话',
  cover       varchar(255) DEFAULT NULL COMMENT '封面图',
  intro       varchar(500) DEFAULT NULL COMMENT '营地介绍',
  open_time   varchar(50)  DEFAULT NULL COMMENT '开放时间',
  status      tinyint      NOT NULL DEFAULT 1 COMMENT '1 营业中 0 停业',
  create_time datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营地表';

-- ------------------------------------------------------------
-- 9. 房车表（文档 4.4）
-- status：1 可租 2 租出 3 维修；audit_status 为平台审核状态（车辆审核功能点）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS rv;
CREATE TABLE rv (
  id               bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  plate_no         varchar(20)   NOT NULL COMMENT '车牌',
  model            varchar(50)   NOT NULL COMMENT '车型',
  category         varchar(30)   DEFAULT NULL COMMENT '车型分类：自行式/拖挂式/越野房车/轻卡',
  seats            int           NOT NULL COMMENT '核载人数',
  beds             int           NOT NULL COMMENT '床位',
  daily_price      decimal(10,2) NOT NULL COMMENT '日租金',
  deposit          decimal(10,2) NOT NULL COMMENT '押金',
  cover_image      varchar(255)  DEFAULT NULL COMMENT '列表封面图',
  images           text          DEFAULT NULL COMMENT '图集 JSON 数组',
  insurance_expire date          DEFAULT NULL COMMENT '保险到期日',
  mileage          int           DEFAULT NULL COMMENT '当前里程 km',
  fuel             decimal(5,2)  DEFAULT NULL COMMENT '当前油量百分比',
  store_id         bigint        NOT NULL COMMENT '所属门店',
  camp_id          bigint        DEFAULT NULL COMMENT '常驻营地',
  audit_status     tinyint       NOT NULL DEFAULT 1 COMMENT '0 待审核 1 已通过 2 已驳回',
  status           tinyint       NOT NULL DEFAULT 1 COMMENT '1 可租 2 租出 3 维修',
  remark           varchar(255)  DEFAULT NULL COMMENT '备注',
  create_time      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time      datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted          tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除 0 正常 1 删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rv_plate (plate_no),
  KEY idx_rv_store (store_id),
  KEY idx_rv_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房车表';

-- ------------------------------------------------------------
-- 10. 租车订单表（文档 4.4）
-- status：0 待支付 1 待取车 2 租用中 3 已还车 4 已结算 5 已取消
-- ------------------------------------------------------------
DROP TABLE IF EXISTS rv_order;
CREATE TABLE rv_order (
  id                   bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_no             varchar(32)   NOT NULL COMMENT '订单号',
  rv_id                bigint        NOT NULL COMMENT '车辆',
  customer_id          bigint        NOT NULL COMMENT '租客',
  store_id             bigint        NOT NULL COMMENT '取还车门店',
  start_date           date          NOT NULL COMMENT '取车日期',
  end_date             date          NOT NULL COMMENT '还车日期',
  days                 int           NOT NULL DEFAULT 1 COMMENT '租期天数',
  amount               decimal(10,2) NOT NULL COMMENT '租金',
  deposit              decimal(10,2) NOT NULL COMMENT '押金',
  deposit_violation    decimal(10,2) NOT NULL DEFAULT 2000.00 COMMENT '其中违章押金（30 天后释放）',
  pile_fee             decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '营地水电费',
  damage_fee           decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '损伤扣款',
  fuel_fee             decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '油量差额',
  overtime_fee         decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '超时费',
  settlement_amount    decimal(10,2) DEFAULT NULL COMMENT '结算退还押金',
  status               tinyint       NOT NULL DEFAULT 0 COMMENT '0 待支付 1 待取车 2 租用中 3 已还车 4 已结算 5 已取消',
  pickup_time          datetime      DEFAULT NULL COMMENT '实际取车时间',
  return_time          datetime      DEFAULT NULL COMMENT '实际还车时间',
  deposit_release_date date          DEFAULT NULL COMMENT '违章押金释放日',
  cancel_reason        varchar(200)  DEFAULT NULL COMMENT '取消原因',
  remark               varchar(255)  DEFAULT NULL COMMENT '备注',
  create_time          datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  update_time          datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted              tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除 0 正常 1 删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_customer (customer_id),
  KEY idx_order_rv (rv_id),
  KEY idx_order_status (status),
  KEY idx_order_create (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租车订单表';

-- ------------------------------------------------------------
-- 11. 验车记录表（文档 4.4）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS inspection;
CREATE TABLE inspection (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id    bigint       NOT NULL COMMENT '订单',
  type        tinyint      NOT NULL COMMENT '1 取车 2 还车',
  images      text         DEFAULT NULL COMMENT '车身照片 JSON 数组',
  mileage     int          NOT NULL COMMENT '里程',
  fuel        decimal(5,2) DEFAULT NULL COMMENT '油量百分比',
  damages     varchar(500) DEFAULT NULL COMMENT '发现的损伤',
  damage_fee  decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '定损金额',
  inspector_id bigint      DEFAULT NULL COMMENT '验车人',
  inspect_time datetime    NOT NULL COMMENT '验车时间',
  remark      varchar(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_inspect_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验车记录表';

-- ------------------------------------------------------------
-- 12. 营地水电桩表（文档 4.4）
-- type：1 电 2 水 3 水电一体；status：0 空闲 1 使用中 2 故障
-- ------------------------------------------------------------
DROP TABLE IF EXISTS camp_pile;
CREATE TABLE camp_pile (
  id             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  camp_id        bigint       NOT NULL COMMENT '营地',
  pile_no        varchar(20)  NOT NULL COMMENT '桩号',
  type           tinyint      NOT NULL COMMENT '1 电 2 水 3 水电一体',
  price_per_kwh  decimal(8,2) DEFAULT NULL COMMENT '电价（元/kWh）',
  price_per_ton  decimal(8,2) DEFAULT NULL COMMENT '水价（元/吨）',
  connector      varchar(50)  DEFAULT NULL COMMENT '接口规格',
  total_kwh      decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计电量',
  status         tinyint      NOT NULL DEFAULT 0 COMMENT '0 空闲 1 使用中 2 故障',
  remark         varchar(255) DEFAULT NULL COMMENT '备注',
  create_time    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pile_no (pile_no),
  KEY idx_pile_camp (camp_id),
  KEY idx_pile_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营地水电桩表';

-- ------------------------------------------------------------
-- 13. 桩位使用记录表（文档 4.4）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS pile_usage;
CREATE TABLE pile_usage (
  id         bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  usage_no   varchar(32)   NOT NULL COMMENT '使用单号',
  pile_id    bigint        NOT NULL COMMENT '桩位',
  order_id   bigint        DEFAULT NULL COMMENT '关联租车订单',
  user_id    bigint        DEFAULT NULL COMMENT '使用者',
  start_time datetime      NOT NULL COMMENT '开始时间',
  end_time   datetime      DEFAULT NULL COMMENT '结束时间',
  kwh        decimal(8,2)  DEFAULT NULL COMMENT '用电量',
  amount     decimal(10,2) DEFAULT NULL COMMENT '费用',
  status     tinyint       NOT NULL DEFAULT 1 COMMENT '1 进行中 2 已结算',
  create_time datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_usage_no (usage_no),
  KEY idx_usage_pile (pile_id),
  KEY idx_usage_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='桩位使用记录表';

-- ------------------------------------------------------------
-- 14. 驾照表（文档 3.1 驾照核验功能点：上传驾照、人工审核）
-- audit_status：0 待审核 1 已通过 2 已驳回
-- ------------------------------------------------------------
DROP TABLE IF EXISTS driver_license;
CREATE TABLE driver_license (
  id           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      bigint       NOT NULL COMMENT '租客',
  license_no   varchar(40)  NOT NULL COMMENT '驾照号',
  license_class varchar(10) NOT NULL COMMENT '准驾车型',
  image        varchar(255) NOT NULL COMMENT '驾照照片',
  expire_date  date         NOT NULL COMMENT '有效期至',
  audit_status tinyint      NOT NULL DEFAULT 0 COMMENT '0 待审核 1 已通过 2 已驳回',
  audit_remark varchar(255) DEFAULT NULL COMMENT '审核意见',
  audit_by     bigint       DEFAULT NULL COMMENT '审核人',
  audit_time   datetime     DEFAULT NULL COMMENT '审核时间',
  create_time  datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  PRIMARY KEY (id),
  KEY idx_license_user (user_id),
  KEY idx_license_status (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾照表';

-- ------------------------------------------------------------
-- 15. 违章表（文档 3.4 规则 3：违章从押金扣除）
-- status：0 待处理 1 已扣款 2 申诉中
-- ------------------------------------------------------------
DROP TABLE IF EXISTS violation;
CREATE TABLE violation (
  id            bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  violation_no  varchar(32)   NOT NULL COMMENT '违章编号',
  rv_id         bigint        NOT NULL COMMENT '车辆',
  order_id      bigint        DEFAULT NULL COMMENT '关联订单',
  plate_no      varchar(20)   NOT NULL COMMENT '车牌',
  happen_time   datetime      NOT NULL COMMENT '违章时间',
  place         varchar(200)  NOT NULL COMMENT '地点',
  reason        varchar(200)  NOT NULL COMMENT '事由',
  fine          decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '罚款',
  points        int           NOT NULL DEFAULT 0 COMMENT '扣分',
  status        tinyint       NOT NULL DEFAULT 0 COMMENT '0 待处理 1 已扣款 2 申诉中',
  deduct_amount decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '已扣金额',
  handle_time   datetime      DEFAULT NULL COMMENT '处理时间',
  create_time   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_violation_no (violation_no),
  KEY idx_violation_order (order_id),
  KEY idx_violation_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='违章表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 初始数据
-- ============================================================

-- ---------- 角色 ----------
INSERT INTO sys_role (id, code, name, permissions, remark, create_time) VALUES
(1, 'PLATFORM', '平台运营', '["rv:audit","order:read","deposit:release","violation:handle","notice:write","user:manage","role:manage","menu:manage","log:read"]', '全平台车辆审核、订单监管、押金释放与系统设置', '2026-05-06 09:00:00'),
(2, 'STORE',    '门店',     '["rv:read","rv:write","license:audit","order:read","order:pickup","order:return","inspection:write","deposit:refund"]', '本店车辆维护、驾照核验、取还车验车、押金处理', '2026-05-06 09:00:00'),
(3, 'CAMP',     '营地',     '["pile:read","pile:write","pile:control","usage:read","camp:write"]', '桩位管理、水电计费、营地资料维护', '2026-05-06 09:00:00'),
(4, 'RENTER',   '租客',     '["rv:read","order:create","order:cancel","license:submit","pile:use","notice:read"]', '选车下单、取还车、营地补能', '2026-05-06 09:00:00');

-- ---------- 菜单（平台 / 门店 / 营地 / 租客 四套） ----------
INSERT INTO sys_menu (id, parent_id, name, path, icon, sort, visible) VALUES
-- 平台
(10, 0,  '运营总览',   '/platform/dashboard',  'dashboard', 1, 1),
(11, 0,  '车辆与保险', NULL,                   'rv',        2, 1),
(12, 11, '车辆审核',   '/platform/rv-audit',   'audit',     1, 1),
(13, 11, '保险管理',   '/platform/insurance',  'insurance', 2, 1),
(14, 0,  '订单与风控', NULL,                   'order',     3, 1),
(15, 14, '订单监管',   '/platform/orders',     'order',     1, 1),
(16, 14, '押金释放',   '/platform/deposits',   'deposit',   2, 1),
(17, 14, '违章处理',   '/platform/violations', 'violation', 3, 1),
(18, 0,  '运营',       NULL,                   'notice',    4, 1),
(19, 18, '公告管理',   '/platform/notices',    'notice',    1, 1),
(20, 0,  '系统设置',   NULL,                   'settings',  5, 1),
(21, 20, '用户管理',   '/platform/users',      'user',      1, 1),
(22, 20, '角色权限',   '/platform/roles',      'role',      2, 1),
(23, 20, '菜单管理',   '/platform/menus',      'menu',      3, 1),
(24, 20, '操作日志',   '/platform/logs',       'log',       4, 1),
-- 门店
(30, 0,  '门店看板',   '/store/dashboard',     'dashboard', 1, 1),
(31, 0,  '本店经营',   NULL,                   'rv',        2, 1),
(32, 31, '车辆管理',   '/store/rvs',           'rv',        1, 1),
(33, 0,  '租前管理',   NULL,                   'license',   3, 1),
(34, 33, '驾照核验',   '/store/licenses',      'license',   1, 1),
(35, 33, '订单与取还车','/store/orders',       'order',     2, 1),
(36, 0,  '租后管理',   NULL,                   'inspect',   4, 1),
(37, 36, '验车记录',   '/store/inspections',   'inspect',   1, 1),
(38, 36, '押金处理',   '/store/deposits',      'deposit',   2, 1),
-- 营地
(40, 0,  '营地看板',   '/camp/dashboard',      'dashboard', 1, 1),
(41, 0,  '营地现场',   NULL,                   'pile',      2, 1),
(42, 41, '桩位管理',   '/camp/piles',          'pile',      1, 1),
(43, 0,  '计费管理',   NULL,                   'wallet',    3, 1),
(44, 43, '计费记录',   '/camp/usages',         'wallet',    1, 1),
(45, 0,  '设置',       NULL,                   'settings',  4, 1),
(46, 45, '营地资料',   '/camp/info',           'settings',  1, 1),
-- 租客
(50, 0,  '首页',       '/renter/home',         'dashboard', 1, 1),
(51, 0,  '找房车',     '/renter/rvs',          'rv',        2, 1),
(52, 0,  '我的订单',   '/renter/orders',       'order',     3, 1),
(53, 0,  '营地桩位',   '/renter/piles',        'pile',      4, 1),
(54, 0,  '公告',       '/renter/notices',      'notice',    5, 1);

INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),(1,16),(1,17),(1,18),(1,19),(1,20),(1,21),(1,22),(1,23),(1,24),
(2,30),(2,31),(2,32),(2,33),(2,34),(2,35),(2,36),(2,37),(2,38),
(3,40),(3,41),(3,42),(3,43),(3,44),(3,45),(3,46),
(4,50),(4,51),(4,52),(4,53),(4,54);

-- ---------- 营地 ----------
INSERT INTO camp (id, name, address, contact, phone, cover, intro, open_time, status, create_time) VALUES
(1, '湖畔营地', '湖州市德清县莫干山镇湖畔路 18 号', '沈岚', '0572-8877 1122', '/uploads/seed/camp/01.jpg', '临湖草坪营位 24 个，支持房车停靠与帐篷露营；水电一体桩 12 个，另设 6 个电桩与 4 个水桩。', '全年 08:00 - 22:00', 1, '2026-05-08 10:20:00'),
(2, '山谷营地', '安吉县天荒坪镇山谷路 6 号', '许川', '0572-8833 5566', '/uploads/seed/camp/02.jpg', '山谷林间营位 16 个，夏季避暑首选；设 6 个水电一体桩位，夜间有值班员。', '4 月 - 11 月 08:30 - 21:30', 1, '2026-05-15 14:00:00'),
(3, '森林营地', '杭州市临安区青山湖街道林场 3 号', '程野', '0571-8866 2211', '/uploads/seed/camp/03.jpg', '森林营位 12 个，遮荫良好；4 个电桩 + 2 个水桩，适合短途周末。', '全年 09:00 - 20:00', 1, '2026-06-02 09:40:00'),
(4, '沙丘营地', '湖州市长兴县沙丘公路 88 号', '闻溪', '0572-8811 9090', '/uploads/seed/camp/04.jpg', '沙丘景观营位 10 个，日落视野开阔；2 个电桩支持 32A 快充。', '3 月 - 12 月 09:00 - 21:00', 1, '2026-06-20 11:10:00');

-- ---------- 用户（admin/admin123；其余 123456） ----------
INSERT INTO sys_user (id, username, password, real_name, phone, avatar, role_code, store_id, camp_id, position, status, last_login_at, create_time, update_time, deleted) VALUES
(1, 'admin',    '$2b$10$LR.0PSvfbZJHmbqYOqjdGuiboL8YP150dWxc39LbGSQBy5aCaH4ky', '平台管理员', '13800000001', '/uploads/seed/avatar/01.jpg', 'PLATFORM', NULL, NULL, '运营负责人', 1, '2026-11-01 09:20:00', '2026-05-06 09:00:00', '2026-11-01 09:20:00', 0),
(2, 'store01',  '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '吴迪', '13700004412', '/uploads/seed/avatar/03.jpg', 'STORE', 1, NULL, '门店店长', 1, '2026-11-01 08:55:00', '2026-05-09 10:00:00', '2026-11-01 08:55:00', 0),
(3, 'store02',  '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '陆川', '13700005523', '/uploads/seed/avatar/08.jpg', 'STORE', 2, NULL, '门店店长', 1, '2026-10-31 18:40:00', '2026-05-20 10:30:00', '2026-10-31 18:40:00', 0),
(4, 'camp01',   '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '沈岚', '13600007781', '/uploads/seed/avatar/04.jpg', 'CAMP', NULL, 1, '营地管理员', 1, '2026-10-31 20:10:00', '2026-05-08 10:30:00', '2026-10-31 20:10:00', 0),
(5, 'camp02',   '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '许川', '13600003327', '/uploads/seed/avatar/07.jpg', 'CAMP', NULL, 2, '营地技术员', 1, '2026-10-30 09:05:00', '2026-05-15 14:10:00', '2026-10-30 09:05:00', 0),
(6, 'renter01', '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '陈晓', '13800006621', '/uploads/seed/avatar/02.jpg', 'RENTER', NULL, NULL, NULL, 1, '2026-11-01 07:40:00', '2026-06-11 15:20:00', '2026-11-01 07:40:00', 0),
(7, 'renter02', '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '林墨', '13900002207', '/uploads/seed/avatar/05.jpg', 'RENTER', NULL, NULL, NULL, 1, '2026-10-31 21:15:00', '2026-06-25 09:30:00', '2026-10-31 21:15:00', 0),
(8, 'renter03', '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '周宜', '13700008890', '/uploads/seed/avatar/06.jpg', 'RENTER', NULL, NULL, NULL, 1, '2026-10-30 11:05:00', '2026-07-03 13:40:00', '2026-10-30 11:05:00', 0),
(9, 'renter04', '$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '赵启', '13500003345', '/uploads/seed/avatar/05.jpg', 'RENTER', NULL, NULL, NULL, 0, '2026-10-29 09:20:00', '2026-07-18 10:10:00', '2026-10-29 09:20:00', 0),
(10, 'renter05','$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '孙岚', '13400001198', '/uploads/seed/avatar/07.jpg', 'RENTER', NULL, NULL, NULL, 1, '2026-10-26 16:30:00', '2026-08-05 11:00:00', '2026-10-26 16:30:00', 0),
(11, 'renter06','$2b$10$c.RuMX8kzT.vXlD9ZjDhzunGYUINSN6Rju4MKd07MLJ7pzuxAZXmy', '何夕', '13300007734', '/uploads/seed/avatar/02.jpg', 'RENTER', NULL, NULL, NULL, 1, '2026-10-31 12:20:00', '2026-08-22 09:15:00', '2026-10-31 12:20:00', 0);

-- ---------- 房车（12 台，图片按 (i*7)%8+1 轮换，相邻不同图） ----------
INSERT INTO rv (id, plate_no, model, category, seats, beds, daily_price, deposit, cover_image, images, insurance_expire, mileage, fuel, store_id, camp_id, audit_status, status, remark, create_time, update_time, deleted) VALUES
(1, '浙A·8F27X', '云途 C6 自行式', '自行式', 6, 4, 880.00, 5000.00, '/uploads/seed/rv/01.jpg', '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/08.jpg","/uploads/seed/rv/07.jpg","/uploads/seed/rv/04.jpg"]', '2027-03-12', 32400, 92.00, 1, 1, 1, 2, '主力车型，2024 年上牌', '2026-05-09 10:20:00', '2026-10-29 09:32:00', 0),
(2, '浙A·3K91L', '云途 T5 拖挂', '拖挂式', 4, 3, 620.00, 3000.00, '/uploads/seed/rv/02.jpg', '["/uploads/seed/rv/02.jpg","/uploads/seed/rv/06.jpg","/uploads/seed/rv/05.jpg"]', '2026-12-01', 18720, 95.00, 1, 1, 1, 1, '拖挂需 A2 或加装拖车钩', '2026-05-12 14:00:00', '2026-10-28 16:10:00', 0),
(3, '浙A·1D55N', '远行者 B8 越野', '越野房车', 5, 4, 1280.00, 8000.00, '/uploads/seed/rv/03.jpg', '["/uploads/seed/rv/03.jpg","/uploads/seed/rv/01.jpg","/uploads/seed/rv/08.jpg"]', '2027-06-30', 26510, 88.00, 1, 2, 1, 2, '四驱越野底盘', '2026-05-18 09:30:00', '2026-10-20 10:00:00', 0),
(4, '浙A·6T02M', '牧野 A4 轻卡', '轻卡', 6, 5, 960.00, 6000.00, '/uploads/seed/rv/04.jpg', '["/uploads/seed/rv/04.jpg","/uploads/seed/rv/05.jpg","/uploads/seed/rv/02.jpg"]', '2026-11-30', 41280, 76.00, 2, 2, 1, 1, '大空间，适合家庭长途', '2026-06-02 10:10:00', '2026-10-31 15:20:00', 0),
(5, '浙A·2W88R', '湖畔 C2 露营车', '自行式', 4, 2, 480.00, 2000.00, '/uploads/seed/rv/05.jpg', '["/uploads/seed/rv/05.jpg","/uploads/seed/rv/01.jpg"]', '2026-11-20', 29860, 90.00, 1, 3, 0, 4, '新入车辆，等待平台审核', '2026-10-31 08:20:00', '2026-10-31 08:20:00', 0),
(6, '浙A·9P30Q', '征途 X9 越野', '越野房车', 5, 4, 1420.00, 9000.00, '/uploads/seed/rv/06.jpg', '["/uploads/seed/rv/06.jpg","/uploads/seed/rv/03.jpg"]', '2027-01-08', 38600, 65.00, 1, 4, 1, 3, '变速箱异响，维修中', '2026-06-15 11:00:00', '2026-10-27 17:30:00', 0),
(7, '浙A·5H14K', '云途 C8 自行式', '自行式', 6, 4, 860.00, 5000.00, '/uploads/seed/rv/07.jpg', '["/uploads/seed/rv/07.jpg","/uploads/seed/rv/08.jpg","/uploads/seed/rv/04.jpg"]', '2027-02-18', 22140, 98.00, 2, 2, 1, 1, '2025 年上牌', '2026-07-01 09:00:00', '2026-10-25 09:40:00', 0),
(8, '浙A·7B62J', '云途 T7 拖挂', '拖挂式', 4, 3, 600.00, 3000.00, '/uploads/seed/rv/08.jpg', '["/uploads/seed/rv/08.jpg","/uploads/seed/rv/02.jpg"]', '2026-12-15', 16380, 84.00, 2, 3, 1, 1, '轻量化拖挂', '2026-07-10 15:20:00', '2026-10-22 11:10:00', 0),
(9, '浙A·4N08S', '牧野 A6 轻卡', '轻卡', 6, 5, 940.00, 6000.00, '/uploads/seed/rv/01.jpg', '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/03.jpg"]', '2027-04-02', 35420, 71.00, 1, 1, 1, 2, '长租优先', '2026-08-02 10:40:00', '2026-10-18 14:20:00', 0),
(10,'浙A·0R55T', '湖畔 C4 露营车', '自行式', 4, 2, 500.00, 2000.00, '/uploads/seed/rv/02.jpg', '["/uploads/seed/rv/02.jpg","/uploads/seed/rv/06.jpg"]', '2027-05-11', 19640, 93.00, 2, 3, 1, 1, '周末短租热门', '2026-08-15 09:10:00', '2026-10-30 16:50:00', 0),
(11,'浙A·8M31C', '远行者 B10 越野', '越野房车', 5, 4, 1300.00, 8000.00, '/uploads/seed/rv/03.jpg', '["/uploads/seed/rv/03.jpg","/uploads/seed/rv/07.jpg"]', '2027-07-20', 15420, 96.00, 1, 4, 1, 1, '沙丘线路专用', '2026-09-01 11:30:00', '2026-10-20 09:20:00', 0),
(12,'浙A·6E47U', '云途 C9 自行式', '自行式', 6, 4, 900.00, 5000.00, '/uploads/seed/rv/04.jpg', '["/uploads/seed/rv/04.jpg","/uploads/seed/rv/01.jpg"]', '2027-03-30', 11260, 100.00, 2, 2, 1, 1, '2026 年新车上线', '2026-09-20 14:30:00', '2026-10-29 10:10:00', 0);

-- ---------- 驾照（6 条，覆盖待审 / 通过 / 驳回） ----------
INSERT INTO driver_license (id, user_id, license_no, license_class, image, expire_date, audit_status, audit_remark, audit_by, audit_time, create_time) VALUES
(1, 6,  '330106199406122318', 'C1', '/uploads/seed/avatar/02.jpg', '2031-06-30', 1, '证件清晰，准驾车型符合要求', 2, '2026-10-12 10:20:00', '2026-10-12 09:40:00'),
(2, 7,  '330203199201151042', 'C1', '/uploads/seed/avatar/03.jpg', '2029-11-15', 1, '通过', 2, '2026-10-20 11:05:00', '2026-10-20 10:30:00'),
(3, 8,  '330521198807060071', 'C1', '/uploads/seed/avatar/04.jpg', '2027-04-02', 1, '通过', 3, '2026-10-22 15:40:00', '2026-10-22 14:50:00'),
(4, 9,  '331021198512099920', 'B2', '/uploads/seed/avatar/05.jpg', '2025-12-31', 2, '驾照已过期，请更新后重新提交', 2, '2026-10-29 09:40:00', '2026-10-29 09:20:00'),
(5, 10, '330104198611203344', 'C1', '/uploads/seed/avatar/06.jpg', '2030-08-19', 1, '通过', 2, '2026-09-02 10:10:00', '2026-09-02 09:30:00'),
(6, 11, '330110199709174421', 'C1', '/uploads/seed/avatar/07.jpg', '2032-01-25', 0, NULL, NULL, NULL, '2026-11-01 08:40:00');

-- ---------- 订单（18 条，create_time 覆盖 2026-05 ~ 2026-11） ----------
INSERT INTO rv_order (id, order_no, rv_id, customer_id, store_id, start_date, end_date, days, amount, deposit, deposit_violation, pile_fee, damage_fee, fuel_fee, overtime_fee, settlement_amount, status, pickup_time, return_time, deposit_release_date, cancel_reason, remark, create_time, update_time, deleted) VALUES
-- 租用中
(1,  'YT202610290001', 1,  6,  1, '2026-10-29', '2026-11-03', 5, 4400.00, 5000.00, 2000.00, 71.82, 0.00, 0.00, 0.00, NULL, 2, '2026-10-29 09:32:00', NULL, NULL, NULL, '湖畔营地补能两次', '2026-10-26 20:15:00', '2026-11-01 07:40:00', 0),
(2,  'YT202610300007', 9,  8,  1, '2026-10-30', '2026-11-02', 3, 2820.00, 6000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, NULL, 2, '2026-10-30 10:05:00', NULL, NULL, NULL, '山路较多，已提示减速', '2026-10-28 15:12:00', '2026-10-30 10:05:00', 0),
-- 待取车
(3,  'YT202610310008', 7,  7,  2, '2026-11-01', '2026-11-04', 3, 2580.00, 5000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, NULL, 1, NULL, NULL, NULL, NULL, '客户要求 09:30 前取车', '2026-10-31 09:20:00', '2026-10-31 09:25:00', 0),
(4,  'YT202610310009', 12, 11, 2, '2026-11-02', '2026-11-06', 4, 3600.00, 5000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, NULL, 1, NULL, NULL, NULL, NULL, '新车上线首单', '2026-10-31 14:05:00', '2026-10-31 14:10:00', 0),
-- 已还车待结算
(5,  'YT202610250003', 5,  8,  1, '2026-10-25', '2026-10-31', 6, 2880.00, 2000.00, 800.00, 33.48, 380.00, 42.00, 0.00, NULL, 3, '2026-10-25 09:15:00', '2026-10-31 17:20:00', '2026-11-30', NULL, '右后侧划痕已定损', '2026-10-20 11:40:00', '2026-10-31 17:20:00', 0),
-- 已结算
(6,  'YT202610200004', 3,  9,  1, '2026-10-20', '2026-10-24', 4, 5120.00, 8000.00, 3000.00, 0.00, 0.00, 0.00, 0.00, 5000.00, 4, '2026-10-20 09:40:00', '2026-10-24 16:10:00', '2026-11-23', NULL, '违章押金 30 天后释放', '2026-10-15 16:20:00', '2026-10-24 16:30:00', 0),
(7,  'YT202609120005', 2,  7,  1, '2026-09-12', '2026-09-15', 3, 1860.00, 3000.00, 1000.00, 30.24, 0.00, 0.00, 0.00, 3000.00, 4, '2026-09-12 10:00:00', '2026-09-15 15:40:00', '2026-10-15', NULL, NULL, '2026-09-06 19:30:00', '2026-09-15 16:00:00', 0),
(8,  'YT202608050006', 7,  6,  2, '2026-08-05', '2026-08-08', 3, 2580.00, 5000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, 5000.00, 4, '2026-08-05 09:20:00', '2026-08-08 17:05:00', '2026-09-07', NULL, '暑期线路', '2026-08-01 10:15:00', '2026-08-08 17:20:00', 0),
(9,  'YT202607100010', 4,  8,  2, '2026-07-10', '2026-07-14', 4, 3840.00, 6000.00, 2000.00, 38.34, 0.00, 0.00, 0.00, 6000.00, 4, '2026-07-10 09:10:00', '2026-07-14 16:25:00', '2026-08-13', NULL, NULL, '2026-07-04 14:40:00', '2026-07-14 16:40:00', 0),
(10, 'YT202606180011', 9,  10, 1, '2026-06-18', '2026-06-21', 3, 2820.00, 6000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, 6000.00, 4, '2026-06-18 09:50:00', '2026-06-21 15:30:00', '2026-07-21', NULL, NULL, '2026-06-12 11:20:00', '2026-06-21 15:45:00', 0),
(11, 'YT202605220012', 10, 11, 2, '2026-05-22', '2026-05-25', 3, 1500.00, 2000.00, 800.00, 16.92, 0.00, 0.00, 0.00, 2000.00, 4, '2026-05-22 10:20:00', '2026-05-25 14:00:00', '2026-06-24', NULL, NULL, '2026-05-18 09:05:00', '2026-05-25 14:15:00', 0),
-- 已取消
(12, 'YT202610150013', 6,  10, 1, '2026-10-15', '2026-10-18', 3, 4260.00, 9000.00, 3000.00, 0.00, 0.00, 0.00, 0.00, NULL, 5, NULL, NULL, NULL, '行程变更，取车前 72 小时取消', NULL, '2026-10-08 20:10:00', '2026-10-10 09:00:00', 0),
(13, 'YT202609280014', 3,  6,  1, '2026-09-28', '2026-10-01', 3, 3840.00, 8000.00, 3000.00, 0.00, 0.00, 0.00, 0.00, NULL, 5, NULL, NULL, NULL, '车辆维修，门店取消并全额退定金', NULL, '2026-09-24 15:30:00', '2026-09-26 10:20:00', 0),
-- 待支付 / 已过期释放
(14, 'YT202611010015', 11, 6,  1, '2026-11-05', '2026-11-09', 4, 5200.00, 8000.00, 3000.00, 0.00, 0.00, 0.00, 0.00, NULL, 0, NULL, NULL, NULL, NULL, '沙丘线路咨询中', '2026-11-01 08:50:00', '2026-11-01 08:50:00', 0),
(15, 'YT202610260016', 2,  9,  1, '2026-11-08', '2026-11-10', 2, 1240.00, 3000.00, 1000.00, 0.00, 0.00, 0.00, 0.00, NULL, 0, NULL, NULL, NULL, NULL, '超 30 分钟未支付，档期已释放', '2026-10-26 21:00:00', '2026-10-26 21:35:00', 0),
-- 历史跨月补量
(16, 'YT202609050017', 1,  10, 1, '2026-09-05', '2026-09-09', 4, 3520.00, 5000.00, 2000.00, 44.60, 0.00, 78.00, 0.00, 5000.00, 4, '2026-09-05 09:15:00', '2026-09-09 18:20:00', '2026-10-09', NULL, '油量差额 10 升', '2026-08-30 10:40:00', '2026-09-09 18:40:00', 0),
(17, 'YT202608200018', 8,  7,  2, '2026-08-20', '2026-08-23', 3, 1800.00, 3000.00, 1000.00, 0.00, 0.00, 0.00, 120.00, 3000.00, 4, '2026-08-20 09:00:00', '2026-08-23 20:30:00', '2026-09-22', NULL, '超时 2.5 小时', '2026-08-15 16:10:00', '2026-08-23 20:45:00', 0),
(18, 'YT202607020019', 12, 8,  2, '2026-07-02', '2026-07-05', 3, 2700.00, 5000.00, 2000.00, 0.00, 0.00, 0.00, 0.00, 5000.00, 4, '2026-07-02 10:30:00', '2026-07-05 16:00:00', '2026-08-04', NULL, NULL, '2026-06-26 09:30:00', '2026-07-05 16:15:00', 0);

-- ---------- 验车记录（取还车各一次，是定责依据） ----------
INSERT INTO inspection (id, order_id, type, images, mileage, fuel, damages, damage_fee, inspector_id, inspect_time, remark) VALUES
(1,  1, 1, '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/08.jpg","/uploads/seed/rv/07.jpg","/uploads/seed/rv/04.jpg"]', 32400, 92.00, '无新增损伤', 0.00, 2, '2026-10-29 09:32:00', '车身四角与仪表盘各一张'),
(2,  2, 1, '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/03.jpg"]', 35420, 71.00, '左前轮胎压偏低，已补气', 0.00, 2, '2026-10-30 10:05:00', NULL),
(3,  5, 1, '["/uploads/seed/rv/05.jpg","/uploads/seed/rv/01.jpg"]', 29860, 90.00, '无新增损伤', 0.00, 2, '2026-10-25 09:15:00', NULL),
(4,  5, 2, '["/uploads/seed/rv/06.jpg","/uploads/seed/rv/02.jpg","/uploads/seed/rv/05.jpg","/uploads/seed/rv/01.jpg"]', 31180, 63.00, '右后侧车身划痕约 12cm', 380.00, 2, '2026-10-31 17:20:00', '与取车照片对比判定为新增损伤'),
(5,  6, 1, '["/uploads/seed/rv/03.jpg","/uploads/seed/rv/01.jpg"]', 26510, 88.00, '无新增损伤', 0.00, 2, '2026-10-20 09:40:00', NULL),
(6,  6, 2, '["/uploads/seed/rv/03.jpg","/uploads/seed/rv/07.jpg"]', 27960, 82.00, '无新增损伤', 0.00, 2, '2026-10-24 16:10:00', NULL),
(7,  7, 1, '["/uploads/seed/rv/02.jpg","/uploads/seed/rv/06.jpg"]', 18720, 95.00, '无新增损伤', 0.00, 2, '2026-09-12 10:00:00', NULL),
(8,  7, 2, '["/uploads/seed/rv/02.jpg","/uploads/seed/rv/06.jpg"]', 19640, 88.00, '无新增损伤', 0.00, 2, '2026-09-15 15:40:00', NULL),
(9,  8, 1, '["/uploads/seed/rv/07.jpg","/uploads/seed/rv/04.jpg"]', 22140, 98.00, '无新增损伤', 0.00, 3, '2026-08-05 09:20:00', NULL),
(10, 8, 2, '["/uploads/seed/rv/07.jpg","/uploads/seed/rv/08.jpg"]', 24080, 90.00, '无新增损伤', 0.00, 3, '2026-08-08 17:05:00', NULL),
(11, 9, 1, '["/uploads/seed/rv/04.jpg","/uploads/seed/rv/05.jpg"]', 41280, 76.00, '无新增损伤', 0.00, 3, '2026-07-10 09:10:00', NULL),
(12, 9, 2, '["/uploads/seed/rv/04.jpg","/uploads/seed/rv/02.jpg"]', 42860, 70.00, '无新增损伤', 0.00, 3, '2026-07-14 16:25:00', NULL),
(13, 10, 1, '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/03.jpg"]', 32400, 90.00, '无新增损伤', 0.00, 2, '2026-06-18 09:50:00', NULL),
(14, 10, 2, '["/uploads/seed/rv/01.jpg","/uploads/seed/rv/03.jpg"]', 33980, 84.00, '无新增损伤', 0.00, 2, '2026-06-21 15:30:00', NULL);

-- ---------- 桩位（湖畔 12 个 A 区 + 山谷 6 个 B 区） ----------
INSERT INTO camp_pile (id, camp_id, pile_no, type, price_per_kwh, price_per_ton, connector, total_kwh, status, remark, create_time, update_time) VALUES
(1,  1, 'A-01', 3, 1.80, 5.00, '220V 16A / 32A', 420.60, 0, '临湖第一排', '2026-05-08 11:00:00', '2026-11-01 08:10:00'),
(2,  1, 'A-02', 3, 1.80, 5.00, '220V 16A / 32A', 388.20, 0, NULL, '2026-05-08 11:00:00', '2026-10-31 20:40:00'),
(3,  1, 'A-03', 3, 1.80, 5.00, '220V 16A / 32A', 356.00, 0, NULL, '2026-05-08 11:00:00', '2026-10-30 18:20:00'),
(4,  1, 'A-04', 1, 1.80, NULL, '220V 16A', 302.40, 2, '通讯模块离线，已报修', '2026-05-08 11:00:00', '2026-10-29 15:30:00'),
(5,  1, 'A-05', 3, 1.80, 5.00, '220V 16A / 32A', 288.80, 0, NULL, '2026-05-08 11:00:00', '2026-10-28 09:40:00'),
(6,  1, 'A-06', 3, 1.80, 5.00, '220V 16A / 32A', 264.20, 0, NULL, '2026-05-08 11:00:00', '2026-10-27 21:00:00'),
(7,  1, 'A-07', 3, 1.80, 5.00, '220V 16A / 32A', 356.00, 1, '使用中', '2026-05-08 11:00:00', '2026-11-01 08:30:00'),
(8,  1, 'A-08', 3, 1.80, 5.00, '220V 16A / 32A', 240.60, 0, NULL, '2026-05-08 11:00:00', '2026-10-26 19:20:00'),
(9,  1, 'A-09', 1, 1.80, NULL, '220V 16A', 210.40, 0, NULL, '2026-06-10 10:00:00', '2026-10-25 08:50:00'),
(10, 1, 'A-10', 1, 1.80, NULL, '220V 16A', 188.20, 0, NULL, '2026-06-10 10:00:00', '2026-10-24 20:10:00'),
(11, 1, 'A-11', 2, NULL, 5.00, 'DN20 快接', 0.00, 0, '水桩', '2026-06-10 10:00:00', '2026-10-23 17:30:00'),
(12, 1, 'A-12', 2, NULL, 5.00, 'DN20 快接', 0.00, 0, '水桩', '2026-06-10 10:00:00', '2026-10-23 17:30:00'),
(13, 2, 'B-01', 3, 1.75, 5.00, '220V 16A / 32A', 320.80, 0, NULL, '2026-05-15 14:30:00', '2026-10-31 19:00:00'),
(14, 2, 'B-02', 3, 1.75, 5.00, '220V 16A / 32A', 298.40, 1, '使用中', '2026-05-15 14:30:00', '2026-11-01 07:20:00'),
(15, 2, 'B-03', 3, 1.75, 5.00, '220V 16A / 32A', 276.60, 0, NULL, '2026-05-15 14:30:00', '2026-10-30 21:40:00'),
(16, 2, 'B-04', 3, 1.75, 5.00, '220V 16A / 32A', 248.20, 0, NULL, '2026-05-15 14:30:00', '2026-10-29 20:20:00'),
(17, 2, 'B-05', 1, 1.65, NULL, '220V 32A', 302.40, 2, '漏电保护跳闸，待更换模块', '2026-05-15 14:30:00', '2026-10-31 16:10:00'),
(18, 2, 'B-06', 2, NULL, 4.50, 'DN20 快接', 0.00, 0, '水桩', '2026-05-15 14:30:00', '2026-10-28 12:30:00');

-- ---------- 桩位使用记录（按次计费） ----------
INSERT INTO pile_usage (id, usage_no, pile_id, order_id, user_id, start_time, end_time, kwh, amount, status, create_time) VALUES
(1,  'PU202611010001', 7,  1,  6,  '2026-11-01 08:30:00', NULL, NULL, NULL, 1, '2026-11-01 08:30:00'),
(2,  'PU202611010002', 14, 4,  11, '2026-11-01 07:20:00', NULL, NULL, NULL, 1, '2026-11-01 07:20:00'),
(3,  'PU202610300003', 7,  1,  6,  '2026-10-30 19:05:00', '2026-10-31 07:40:00', 21.30, 38.34, 2, '2026-10-30 19:05:00'),
(4,  'PU202610290004', 7,  1,  6,  '2026-10-29 20:12:00', '2026-10-30 07:10:00', 18.60, 33.48, 2, '2026-10-29 20:12:00'),
(5,  'PU202610300005', 1,  2,  8,  '2026-10-30 19:30:00', '2026-10-31 06:50:00', 18.60, 33.48, 2, '2026-10-30 19:30:00'),
(6,  'PU202610280006', 5,  5,  8,  '2026-10-28 21:10:00', '2026-10-29 08:05:00', 16.80, 30.24, 2, '2026-10-28 21:10:00'),
(7,  'PU202610260007', 13, 6,  9,  '2026-10-26 18:40:00', '2026-10-26 23:15:00', 9.40, 16.45, 2, '2026-10-26 18:40:00'),
(8,  'PU202610230008', 14, 6,  9,  '2026-10-23 20:00:00', '2026-10-24 07:20:00', 20.10, 35.18, 2, '2026-10-23 20:00:00'),
(9,  'PU202610210009', 7,  6,  9,  '2026-10-21 19:15:00', '2026-10-22 06:40:00', 19.80, 35.64, 2, '2026-10-21 19:15:00'),
(10, 'PU202609130010', 2,  7,  7,  '2026-09-13 20:30:00', '2026-09-14 07:10:00', 16.80, 30.24, 2, '2026-09-13 20:30:00'),
(11, 'PU202609130011', 15, 7,  7,  '2026-09-13 20:35:00', '2026-09-14 07:00:00', 18.20, 31.85, 2, '2026-09-13 20:35:00'),
(12, 'PU202608060012', 3,  8,  6,  '2026-08-06 19:40:00', '2026-08-07 07:30:00', 17.40, 31.32, 2, '2026-08-06 19:40:00'),
(13, 'PU202607110013', 4,  9,  8,  '2026-07-11 20:10:00', '2026-07-12 06:20:00', 15.60, 28.08, 2, '2026-07-11 20:10:00'),
(14, 'PU202607110014', 16, 9,  8,  '2026-07-11 20:15:00', '2026-07-12 06:30:00', 21.30, 37.28, 2, '2026-07-11 20:15:00'),
(15, 'PU202606190015', 6,  10, 10, '2026-06-19 19:20:00', '2026-06-20 07:00:00', 19.40, 34.92, 2, '2026-06-19 19:20:00'),
(16, 'PU202605230016', 17, 11, 11, '2026-05-23 20:40:00', '2026-05-24 06:10:00', 16.80, 27.72, 2, '2026-05-23 20:40:00');

-- ---------- 违章 ----------
INSERT INTO violation (id, violation_no, rv_id, order_id, plate_no, happen_time, place, reason, fine, points, status, deduct_amount, handle_time, create_time) VALUES
(1, 'VW202610310001', 9,  2,  '浙A·4N08S', '2026-10-31 08:12:00', '杭州绕城高速西段', '超速 20% 以下', 200.00, 3, 0, 0.00, NULL, '2026-10-31 15:00:00'),
(2, 'VW202610290002', 6,  12, '浙A·9P30Q', '2026-10-15 14:40:00', '德清县武康街道', '违法停车', 200.00, 0, 0, 0.00, NULL, '2026-10-29 10:20:00'),
(3, 'VW202610260003', 3,  6,  '浙A·1D55N', '2026-10-22 19:05:00', '安吉县天荒坪镇', '未按规定使用灯光', 100.00, 1, 1, 100.00, '2026-10-26 11:30:00', '2026-10-26 09:10:00'),
(4, 'VW202610280004', 2,  7,  '浙A·3K91L', '2026-09-13 07:30:00', '湖州市吴兴区', '闯红灯', 200.00, 6, 2, 0.00, NULL, '2026-10-28 16:40:00');

-- ---------- 公告 ----------
INSERT INTO sys_notice (id, title, content, target_role, publish_status, publish_at, create_by, create_time) VALUES
(1, '冬季营地水电桩维护公告（11-15 至 11-17）', '湖畔营地 A 区 1-6 号桩位将于 11 月 15 日至 17 日进行线路检修，期间暂停供电。已预订该时段营位的客户可免费调整至 B 区，或联系客服退还电费差额。', NULL, 1, '2026-11-01 09:00:00', 1, '2026-10-31 17:20:00'),
(2, '新增山谷营地 6 个水电一体桩位', '山谷营地 B 区新增 6 个水电一体桩位，已全部接入计费系统，支持 220V 16A / 32A 两种接口。', NULL, 1, '2026-10-28 14:20:00', 1, '2026-10-28 11:00:00'),
(3, '关于违章押金 30 天释放规则的说明', '还车后违章押金保留 30 天，期间如产生违章将从押金中扣除罚款与代办费；30 天内无违章则自动释放。租客可在「我的订单」查看释放日期。', 'RENTER', 1, '2026-10-20 10:05:00', 1, '2026-10-19 16:40:00'),
(4, '门店验车照片上传规范（v2）', '取还车验车需上传车身四角与仪表盘照片，共不少于 4 张；还车时须与取车照片同角度拍摄，便于损伤对比定责。', 'STORE', 0, NULL, 1, '2026-10-25 09:30:00');

-- ---------- 文件记录 ----------
INSERT INTO sys_file (id, biz_type, origin_name, storage_path, file_size, mime_type, uploader_id, create_time) VALUES
(1, 'rv',      'rv-01.jpg',   '/uploads/seed/rv/01.jpg',    131072, 'image/jpeg', 2, '2026-05-09 10:20:00'),
(2, 'rv',      'rv-03.jpg',   '/uploads/seed/rv/03.jpg',    134144, 'image/jpeg', 2, '2026-05-18 09:30:00'),
(3, 'avatar',  'avatar-02.jpg','/uploads/seed/avatar/02.jpg', 131072, 'image/jpeg', 6, '2026-06-11 15:20:00'),
(4, 'license', 'license-01.jpg','/uploads/seed/avatar/03.jpg', 122880, 'image/jpeg', 7, '2026-10-20 10:30:00');

-- ---------- 操作日志 ----------
INSERT INTO sys_operation_log (operator_id, module, action, request_uri, request_method, params, ip, cost_ms, create_time) VALUES
(1, '车辆审核', '通过 云途 C6 审核', '/api/platform/rv-audit/1', 'PUT', '[1, {"auditStatus":1}]', '10.0.0.12', 38, '2026-05-09 10:25:00'),
(1, '押金释放', '释放押金 YT202609120005', '/api/platform/deposits/7/release', 'PUT', '[7]', '10.0.0.12', 57, '2026-10-15 10:05:00'),
(2, '取还车', '提交还车验车 YT202610250003', '/api/inspection', 'POST', '[{"orderId":5,"type":2}]', '10.0.0.31', 126, '2026-10-31 17:20:00'),
(2, '驾照核验', '驳回 赵启 驾照', '/api/store/licenses/4/audit', 'PUT', '[4, {"auditStatus":2}]', '10.0.0.31', 31, '2026-10-29 09:40:00'),
(4, '桩位', '启动充电 A-07', '/api/pile/start', 'POST', '[{"pileNo":"A-07"}]', '10.0.0.44', 22, '2026-11-01 08:30:00'),
(4, '桩位', '结束充电 A-07', '/api/pile/stop', 'POST', '[{"usageId":3}]', '10.0.0.44', 24, '2026-10-31 07:40:00'),
(6, '订单', '创建订单 YT202610290001', '/api/order', 'POST', '[{"rvId":1}]', '10.0.0.88', 94, '2026-10-26 20:15:00'),
(1, '公告', '发布公告 冬季营地水电桩维护公告', '/api/platform/notices', 'POST', '[{"title":"冬季营地水电桩维护公告"}]', '10.0.0.12', 45, '2026-11-01 09:00:00');

-- ============================================================
-- 自检：各表行数
-- ============================================================
SELECT 'sys_user' AS t, COUNT(*) AS c FROM sys_user
UNION ALL SELECT 'sys_role', COUNT(*) FROM sys_role
UNION ALL SELECT 'sys_menu', COUNT(*) FROM sys_menu
UNION ALL SELECT 'sys_role_menu', COUNT(*) FROM sys_role_menu
UNION ALL SELECT 'sys_file', COUNT(*) FROM sys_file
UNION ALL SELECT 'sys_notice', COUNT(*) FROM sys_notice
UNION ALL SELECT 'sys_operation_log', COUNT(*) FROM sys_operation_log
UNION ALL SELECT 'camp', COUNT(*) FROM camp
UNION ALL SELECT 'rv', COUNT(*) FROM rv
UNION ALL SELECT 'rv_order', COUNT(*) FROM rv_order
UNION ALL SELECT 'inspection', COUNT(*) FROM inspection
UNION ALL SELECT 'camp_pile', COUNT(*) FROM camp_pile
UNION ALL SELECT 'pile_usage', COUNT(*) FROM pile_usage
UNION ALL SELECT 'driver_license', COUNT(*) FROM driver_license
UNION ALL SELECT 'violation', COUNT(*) FROM violation;
