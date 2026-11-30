-- ================================
-- 添加 is_admin 字段到 edu_teacher_agent 表
-- 用于标识教师在特定代理商下是否为管理员
-- 执行日期：2026-11-07
-- ================================

-- 1. 添加 is_admin 字段
ALTER TABLE `edu_teacher_agent`
ADD COLUMN `is_admin` tinyint(1) NOT NULL DEFAULT 0
COMMENT '是否为代理商管理员（0：否；1：是）'
AFTER `status`;

-- 2. 添加复合索引以优化查询性能
-- 查询某个代理商的管理员列表
ALTER TABLE `edu_teacher_agent`
ADD INDEX `idx_agent_admin_status` (`agent_code`, `is_admin`, `status`);

-- 查询某个教师是否为任意代理商的管理员
ALTER TABLE `edu_teacher_agent`
ADD INDEX `idx_teacher_admin` (`teacher_id`, `is_admin`, `status`);

-- ================================
-- 说明：
-- 1. is_admin 字段默认值为 0（非管理员）
-- 2. 现有数据自动继承默认值，无需手动更新
-- 3. 新增的两个索引用于优化以下查询场景：
--    - 查询某个代理商下的所有管理员教师
--    - 查询某个教师在哪些代理商下是管理员
-- ================================
