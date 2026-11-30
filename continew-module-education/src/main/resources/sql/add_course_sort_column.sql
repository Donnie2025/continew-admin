-- ================================
-- 为 edu_course 表添加 sort 排序字段
-- ================================

ALTER TABLE `edu_course` ADD COLUMN `sort` int NOT NULL DEFAULT 999 COMMENT '排序' AFTER `material_name`;

-- 为 sort 字段添加索引（可选，如果需要优化排序查询性能）
-- ALTER TABLE `edu_course` ADD INDEX `idx_sort` (`sort`);

-- ================================
-- 说明
-- ================================
-- 1. sort 字段默认值为 999，值越小排序越靠前
-- 2. 查询时会先按 sort 升序，再按 create_time 倒序排列
-- 3. 已执行该脚本后，可以通过更新 sort 值来调整教室显示顺序
