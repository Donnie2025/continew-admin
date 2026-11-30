-- ====================================
-- 数据库迁移脚本：添加 capability 字段
-- 用途：为 edu_teacher 表新增 capability 字段
-- 日期：2026-10-29
-- ====================================

-- 在 group_name 字段后添加 capability 字段
ALTER TABLE `edu_teacher`
ADD COLUMN `capability` varchar(256) DEFAULT NULL
COMMENT '教学能力标签（Hao-1对1, Group-1对多, ClassIn-ClassIn教室，逗号分隔）'
AFTER `group_name`;

