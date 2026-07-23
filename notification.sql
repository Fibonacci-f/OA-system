-- =========================================================
-- 通知公告功能相关表
-- 说明：本文件为“新增”表，使用 CREATE TABLE IF NOT EXISTS，
--       可单独执行、重复执行均安全，不会清空既有业务数据。
--       执行顺序：在 day.sql 之后执行本文件即可（也可放在 rbac.sql 之后）。
-- 数据库：day
-- =========================================================

-- 通知公告主表
CREATE TABLE IF NOT EXISTS `day`.`notification` (
  `id`          VARCHAR(36)  NOT NULL,
  `title`       VARCHAR(200) NOT NULL COMMENT '标题',
  `content`     TEXT         NULL     COMMENT '正文',
  `publisher`   VARCHAR(50)  DEFAULT NULL COMMENT '发布人',
  `is_top`      TINYINT      DEFAULT 0 COMMENT '是否置顶：1置顶 0否',
  `is_urgent`   TINYINT      DEFAULT 0 COMMENT '是否紧急：1紧急 0否',
  `attachment`  VARCHAR(500) DEFAULT NULL COMMENT '附件文档URL，可空',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- 若表已存在则幂等新增附件列（兼容不支持 ADD COLUMN IF NOT EXISTS 的 MySQL 版本）
DROP PROCEDURE IF EXISTS `day`.`add_notification_attachment_col`;
DELIMITER ;;
CREATE PROCEDURE `day`.`add_notification_attachment_col`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
                 WHERE TABLE_SCHEMA = 'day' AND TABLE_NAME = 'notification' AND COLUMN_NAME = 'attachment') THEN
    ALTER TABLE `day`.`notification` ADD COLUMN `attachment` VARCHAR(500) DEFAULT NULL COMMENT '附件文档URL，可空';
  END IF;
END ;;
DELIMITER ;
CALL `day`.`add_notification_attachment_col`();
DROP PROCEDURE IF EXISTS `day`.`add_notification_attachment_col`;

-- 通知已读记录（员工维度，实现已读/未读、站内信）
CREATE TABLE IF NOT EXISTS `day`.`notification_read` (
  `id`              INT      NOT NULL AUTO_INCREMENT,
  `notification_id` VARCHAR(36) NOT NULL,
  `emp_number`      INT      NOT NULL,
  `read_time`       DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_noti_emp` (`notification_id`, `emp_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;
