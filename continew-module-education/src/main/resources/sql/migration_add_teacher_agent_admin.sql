-- ================================
-- 教师端登录权限增强 - 添加代理商管理员标识
-- 执行日期：2026-11-07
-- 说明：为教师-代理商关联表添加 is_admin 字段，用于控制教师在教室端的管理员权限
-- ================================

-- 1. 添加 is_admin 字段
ALTER TABLE `edu_teacher_agent`
ADD COLUMN `is_admin` tinyint(1) NOT NULL DEFAULT 0
COMMENT '是否为代理商管理员（0：否；1：是）'
AFTER `status`;

-- 2. 添加复合索引以优化查询性能
-- 用于查询某个代理商的所有管理员教师
ALTER TABLE `edu_teacher_agent`
ADD INDEX `idx_agent_admin_status` (`agent_code`, `is_admin`, `status`);

-- 用于查询某个教师是否为任意代理商的管理员
ALTER TABLE `edu_teacher_agent`
ADD INDEX `idx_teacher_admin` (`teacher_id`, `is_admin`, `status`);

-- ================================
-- 验证脚本（可选）
-- ================================

-- 查看表结构，确认字段已添加
-- DESC edu_teacher_agent;

-- 查看索引，确认索引已创建
-- SHOW INDEX FROM edu_teacher_agent;

-- 测试查询：查询某个代理商的所有管理员教师
-- SELECT teacher_id, teacher_name, agent_code
-- FROM edu_teacher_agent
-- WHERE agent_code = 'AGENT001' AND is_admin = 1 AND status = 1;

-- 测试查询：查询某个教师是否为任意代理商的管理员
-- SELECT agent_code
-- FROM edu_teacher_agent
-- WHERE teacher_id = 1 AND is_admin = 1 AND status = 1;

-- ================================
-- 使用说明
-- ================================
-- 1. 现有数据的 is_admin 字段自动设置为 0（非管理员）
-- 2. 新增关联时，通过后台管理界面设置是否为管理员
-- 3. 教师端登录后，可通过以下字段判断权限：
--    - userInfo.agentCodes: 教师所属的所有代理商编码
--    - userInfo.adminAgentCodes: 教师作为管理员的代理商编码
-- 4. 前端可使用 utils/agent.js 中的工具函数判断权限
-- ================================
