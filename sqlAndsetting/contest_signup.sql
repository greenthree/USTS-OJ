-- =====================================================================
-- USTS-OJ 校赛报名模块建表脚本（幂等）
-- 适用环境：MySQL 5.7 / 8.0（对目标 hoj 数据库执行，重复执行安全）
-- 执行示例：mysql -u root -p hoj < sqlAndsetting/contest_signup.sql
-- =====================================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `contest_signup` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `contest_key` varchar(64) NOT NULL COMMENT '赛事活动唯一标识（如 usts-2027）',
  `uid` varchar(32) NOT NULL COMMENT '主站用户UUID（关联 user_info.uuid）',
  `username` varchar(100) NOT NULL COMMENT '主站用户名（关联 user_info.username）',
  `qq_number` varchar(16) NOT NULL COMMENT 'QQ号（5-12位数字）',
  `realname` varchar(64) NOT NULL COMMENT '真实姓名',
  `student_id` varchar(32) NOT NULL COMMENT '学号',
  `college` varchar(64) NOT NULL COMMENT '学院（苏州科技大学19个学院之一）',
  `major_class` varchar(100) NOT NULL COMMENT '专业班级',
  `show_on_public_rank` tinyint(1) NOT NULL DEFAULT '1' COMMENT '公开榜单展示我的OJ账号（1展示，0不展示）',
  `gmt_create` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名创建时间',
  `gmt_modified` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contest_uid` (`contest_key`, `uid`),
  KEY `idx_contest_create` (`contest_key`, `gmt_create`),
  KEY `idx_uid` (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='校赛报名记录表';

-- =====================================================================
-- 回滚 SQL（如需回滚，请确认备份后取消以下语句注释执行）
-- =====================================================================
-- DROP TABLE IF EXISTS `contest_signup`;
