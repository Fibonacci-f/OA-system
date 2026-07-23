/*
 * RBAC 权限管理初始化脚本
 * 目标数据库：day
 * 说明：扩展 admin 表，新增角色/权限/关联表，并初始化 5 个角色、权限数据、
 *       角色-权限绑定，以及将现有管理员分别绑定到对应角色，便于演示与测试。
 */

SET FOREIGN_KEY_CHECKS=0;

-- =========================================================
-- 0. 确保报销/请假业务表结构完整
-- =========================================================
-- reimburse：本脚本完整定义，先 DROP TABLE IF EXISTS 验证再重建，保证结构最新
DROP TABLE IF EXISTS `reimburse`;
CREATE TABLE `reimburse` (
  `id` varchar(36) NOT NULL,
  `number` int(11) NOT NULL,
  `name` varchar(50) NOT NULL,
  `dept_name` varchar(50) NOT NULL,
  `type` varchar(50) NOT NULL,
  `amount` decimal(10,2) NOT NULL,
  `reason` text NOT NULL,
  `invoice` varchar(500) DEFAULT NULL,
  `status` varchar(20) NOT NULL DEFAULT '待审批',
  `apply_time` datetime NOT NULL,
  `approver` varchar(50) DEFAULT NULL,
  `approve_time` datetime DEFAULT NULL,
  `remark` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- leave / admin：既有业务/账户表，含真实数据，禁止 DROP，改用幂等 ALTER
-- （重复执行本脚本时不会因“字段已存在”而报错，且保留原有数据）

-- 0.1 请假表：补充审批相关字段（幂等）
DROP PROCEDURE IF EXISTS `rbac_add_leave_columns`;
DELIMITER ;;
CREATE PROCEDURE `rbac_add_leave_columns`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'leave' AND COLUMN_NAME = 'approver') THEN
    ALTER TABLE `day`.`leave` ADD COLUMN `approver` VARCHAR(50) DEFAULT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'leave' AND COLUMN_NAME = 'approve_time') THEN
    ALTER TABLE `day`.`leave` ADD COLUMN `approve_time` DATETIME DEFAULT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'leave' AND COLUMN_NAME = 'remark') THEN
    ALTER TABLE `day`.`leave` ADD COLUMN `remark` VARCHAR(500) DEFAULT NULL;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'leave' AND COLUMN_NAME = 'attachment') THEN
    ALTER TABLE `day`.`leave` ADD COLUMN `attachment` VARCHAR(500) DEFAULT NULL COMMENT '附件(病假条等)，可空';
  END IF;
END ;;
DELIMITER ;
CALL `rbac_add_leave_columns`();
DROP PROCEDURE IF EXISTS `rbac_add_leave_columns`;

-- 0.2 管理员表：补充手机号、状态、创建时间（幂等）
DROP PROCEDURE IF EXISTS `rbac_add_admin_columns`;
DELIMITER ;;
CREATE PROCEDURE `rbac_add_admin_columns`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'admin' AND COLUMN_NAME = 'phone') THEN
    ALTER TABLE `day`.`admin` ADD COLUMN `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'admin' AND COLUMN_NAME = 'status') THEN
    ALTER TABLE `day`.`admin` ADD COLUMN `status` TINYINT DEFAULT 1 COMMENT '状态：1启用 0禁用';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'admin' AND COLUMN_NAME = 'create_time') THEN
    ALTER TABLE `day`.`admin` ADD COLUMN `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';
  END IF;
END ;;
DELIMITER ;
CALL `rbac_add_admin_columns`();
DROP PROCEDURE IF EXISTS `rbac_add_admin_columns`;

-- =========================================================
-- 2. 角色表
-- =========================================================
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `role_id`     INT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
  `role_name`   VARCHAR(50)  NOT NULL COMMENT '角色名称',
  `role_code`   VARCHAR(50)  NOT NULL COMMENT '角色编码（唯一）',
  `description` VARCHAR(200) DEFAULT NULL COMMENT '角色描述',
  `status`      TINYINT      DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='系统角色表';

-- =========================================================
-- 3. 权限表（1=菜单 2=按钮/接口）
-- =========================================================
DROP TABLE IF EXISTS `sys_permission`;
CREATE TABLE `sys_permission` (
  `perm_id`    INT PRIMARY KEY AUTO_INCREMENT COMMENT '权限ID',
  `perm_name`  VARCHAR(50)  NOT NULL COMMENT '权限名称',
  `perm_code`  VARCHAR(100) NOT NULL COMMENT '权限编码（唯一）',
  `perm_type`  TINYINT      NOT NULL COMMENT '1菜单 2按钮/接口',
  `parent_id`  INT          DEFAULT 0 COMMENT '父权限ID',
  `path`       VARCHAR(100) DEFAULT NULL COMMENT '前端路由',
  `api_url`    VARCHAR(200) DEFAULT NULL COMMENT '后端接口URL',
  `api_method` VARCHAR(10)  DEFAULT NULL COMMENT '请求方法',
  `icon`       VARCHAR(50)  DEFAULT NULL COMMENT '菜单图标',
  `sort_order` INT          DEFAULT 0 COMMENT '排序号',
  `status`     TINYINT      DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_perm_code` (`perm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='系统权限表';

-- =========================================================
-- 4. 角色-权限关联表
-- =========================================================
DROP TABLE IF EXISTS `sys_role_permission`;
CREATE TABLE `sys_role_permission` (
  `id`      INT PRIMARY KEY AUTO_INCREMENT,
  `role_id` INT NOT NULL COMMENT '角色ID',
  `perm_id` INT NOT NULL COMMENT '权限ID',
  UNIQUE KEY `uk_role_perm` (`role_id`, `perm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='角色权限关联表';

-- =========================================================
-- 5. 管理员-角色关联表
-- =========================================================
DROP TABLE IF EXISTS `admin_role`;
CREATE TABLE `admin_role` (
  `id`      INT PRIMARY KEY AUTO_INCREMENT,
  `admin_id` INT NOT NULL COMMENT '管理员ID',
  `role_id` INT NOT NULL COMMENT '角色ID',
  UNIQUE KEY `uk_admin_role` (`admin_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='管理员角色关联表';

-- =========================================================
-- 6. 初始化角色数据
-- =========================================================
INSERT INTO `sys_role` (`role_name`, `role_code`, `description`) VALUES
('超级管理员', 'super_admin',     '拥有系统所有权限，可管理角色与其他管理员'),
('人事管理员', 'hr_admin',        '负责员工、部门、职务信息管理'),
('考勤管理员', 'attendance_admin','负责考勤统计、补签审批、签到记录查询'),
('文案管理员', 'copywriter_admin','负责知识库与通知管理'),
('财务管理员', 'finance_admin',   '负责报销管理');

-- =========================================================
-- 7. 初始化权限数据
-- =========================================================
-- 菜单权限（perm_type=1）
INSERT INTO `sys_permission` (`perm_name`,`perm_code`,`perm_type`,`parent_id`,`path`,`icon`,`sort_order`) VALUES
('数据面板',     'menu:dashboard',        1, 0, '/admin-home/dashboard',     'Odometer',   1),
('员工管理',     'menu:emp',              1, 0, '/admin-home/emp-list',      'User',       2),
('部门管理',     'menu:dept',             1, 0, '/admin-home/dept-manage',   'OfficeBuilding', 3),
('职务管理',     'menu:duty',             1, 0, '/admin-home/duty-manage',   'Briefcase',   4),
('考勤管理',     'menu:attendance',       1, 0, '/admin-home/attendance',    'Clock',       5),
('知识库管理',   'menu:kb',               1, 0, '/admin-home/kb-manage',     'ChatDotRound',6),
('通知管理',     'menu:notification',     1, 0, '/admin-home/notification',  'Bell',        7),
('报销管理',     'menu:reimburse',        1, 0, '/admin-home/reimburse',     'Money',       8),
('请假管理',     'menu:leave',            1, 0, '/admin-home/leave',         'Calendar',   9),
('系统设置',     'menu:system',           1, 0, '/admin-home/system',        'Setting',     10),
-- 考勤子菜单
('已签到列表',   'menu:attendance:signed', 1, 5, '/admin-home/signed-list',  NULL,        1),
('未签到列表',   'menu:attendance:unsigned',1,5, '/admin-home/unsigned-list',NULL,        2),
('考勤统计',     'menu:attendance:stats', 1, 5, '/admin-home/sign-statistics',NULL,      3),
-- 系统设置子菜单
('角色管理',     'menu:system:role',      1, 10, '/admin-home/role-manage',   NULL,        1),
('管理员管理',   'menu:system:admin',     1, 10, '/admin-home/admin-manage',  NULL,        2);

-- 按钮/接口权限（perm_type=2）
INSERT INTO `sys_permission` (`perm_name`,`perm_code`,`perm_type`,`parent_id`,`api_url`,`api_method`) VALUES
-- 员工
('员工-查看','emp:view', 2, 2, '/employees',        'GET'),
('员工-新增','emp:add',  2, 2, '/employees',        'POST'),
('员工-编辑','emp:edit', 2, 2, '/employees/{number}','PUT'),
('员工-删除','emp:delete',2, 2, '/employees/{number}','DELETE'),
-- 部门
('部门-查看','dept:view',2, 3, '/departments',      'GET'),
('部门-新增','dept:add', 2, 3, '/departments',      'POST'),
('部门-编辑','dept:edit',2, 3, '/departments/{id}', 'PUT'),
-- 职务
('职务-查看','duty:view',2, 4, '/duties',           'GET'),
('职务-新增','duty:add', 2, 4, '/duties',           'POST'),
('职务-编辑','duty:edit',2, 4, '/duties/{id}',      'PUT'),
-- 考勤
('考勤-查看','att:view',  2, 5, '/attendance/**',       'GET'),
('考勤-补签','att:approve',2,5, '/attendance/{id}/approve','PUT'),
-- 知识库
('知识库-查看','kb:view',   2, 6, '/kb-docs',            'GET'),
('知识库-新增','kb:add',    2, 6, '/kb-docs',            'POST'),
('知识库-编辑','kb:edit',   2, 6, '/kb-docs/{id}',       'PUT'),
('知识库-删除','kb:delete', 2, 6, '/kb-docs/{id}',       'DELETE'),
('知识库-重建','kb:reload', 2, 6, '/kb-docs/reload-index','POST'),
-- 通知
('通知-查看','notification:view',   2, 7, NULL, 'GET'),
('通知-新增','notification:add',    2, 7, NULL, 'POST'),
('通知-编辑','notification:edit',   2, 7, NULL, 'PUT'),
('通知-删除','notification:delete', 2, 7, NULL, 'DELETE'),
-- 报销
('报销-查看','reimburse:view',      2, 8, '/reimburse',        'GET'),
('报销-新增','reimburse:add',       2, 8, '/reimburse',        'POST'),
('报销-编辑','reimburse:edit',      2, 8, '/reimburse/{id}',   'PUT'),
('报销-删除','reimburse:delete',    2, 8, '/reimburse/{id}',   'DELETE'),
('报销-审批','reimburse:approve',   2, 8, '/reimburse/{id}/approve','PUT'),
('报销-拒绝','reimburse:reject',    2, 8, '/reimburse/{id}/reject','PUT'),
-- 请假
('请假-查看','leave:view',          2, 9, '/leave',            'GET'),
('请假-审批','leave:approve',       2, 9, '/leave/{id}/approve','PUT'),
('请假-拒绝','leave:reject',        2, 9, '/leave/{id}/reject','PUT'),
-- 角色管理
('角色-查看','role:view', 2, 14, '/roles',              'GET'),
('角色-新增','role:add',  2, 14, '/roles',              'POST'),
('角色-编辑','role:edit', 2, 14, '/roles/{id}',         'PUT'),
('角色-删除','role:delete',2, 14, '/roles/{id}',         'DELETE'),
('角色-分配','role:perm', 2, 14, '/roles/{id}/permissions','PUT'),
-- 管理员管理
('管理员-查看','admin:view', 2, 15, '/admins',            'GET'),
('管理员-新增','admin:add',  2, 15, '/admins',            'POST'),
('管理员-编辑','admin:edit', 2, 15, '/admins/{id}',       'PUT'),
('管理员-删除','admin:delete',2, 15, '/admins/{id}',      'DELETE'),
('管理员-分配','admin:role', 2, 15, '/admins/{id}/roles', 'PUT');

-- =========================================================
-- 8. 角色-权限绑定
-- =========================================================
-- 超级管理员：所有权限
INSERT INTO `sys_role_permission` (`role_id`, `perm_id`)
SELECT 1, perm_id FROM sys_permission;

-- 人事管理员：数据面板 + 员工/部门/职务 的查看与增删改 + 请假管理
INSERT INTO `sys_role_permission` (`role_id`, `perm_id`) VALUES
(2, 1),(2, 2),(2, 3),(2, 4),(2, 9),
(2, 16),(2, 17),(2, 18),(2, 19),
(2, 20),(2, 21),(2, 22),
(2, 23),(2, 24),(2, 25),
(2, 43),(2, 44),(2, 45);

-- 考勤管理员：数据面板 + 考勤相关菜单 + 查看/补签
INSERT INTO `sys_role_permission` (`role_id`, `perm_id`) VALUES
(3, 1),(3, 5),(3, 11),(3, 12),(3, 13),
(3, 26),(3, 27);

-- 文案管理员：数据面板 + 知识库 + 通知
INSERT INTO `sys_role_permission` (`role_id`, `perm_id`) VALUES
(4, 1),(4, 6),(4, 7),
(4, 28),(4, 29),(4, 30),(4, 31),(4, 32),
(4, 33),(4, 34),(4, 35),(4, 36);

-- 财务管理员：数据面板 + 报销
INSERT INTO `sys_role_permission` (`role_id`, `perm_id`) VALUES
(5, 1),(5, 8),
(5, 37),(5, 38),(5, 39),(5, 40),(5, 41),(5, 42);

-- =========================================================
-- 9. 现有管理员绑定角色（便于演示测试）
--    chenle(10001) 超级管理员
--    zhanghong(10002) 人事管理员
--    yanjie(10003) 考勤管理员
--    liuping(10004) 文案管理员
--    chenle@987(10005) 财务管理员
-- =========================================================
INSERT INTO `admin_role` (`admin_id`, `role_id`) VALUES
(10001, 1),
(10002, 2),
(10003, 3),
(10004, 4),
(10005, 5);
