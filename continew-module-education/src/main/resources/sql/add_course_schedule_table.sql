-- ================================
-- 课程固定时间表 - ALTER 语句
-- 用途：在现有数据库中添加 edu_course_schedule 表
-- ================================

-- 创建课程固定时间表
CREATE TABLE IF NOT EXISTS `edu_course_schedule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID，关联edu_course表',
  `course_name` varchar(100) DEFAULT NULL COMMENT '课程名称（冗余字段）',
  `teacher_id` bigint(20) DEFAULT NULL COMMENT '授课教师ID，关联edu_teacher表',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '授课教师姓名（冗余字段）',
  `week_day` tinyint(1) NOT NULL COMMENT '星期几（1-周一, 2-周二, 3-周三, 4-周四, 5-周五, 6-周六, 7-周日）',
  `start_time` time NOT NULL COMMENT '上课时间（格式：HH:mm:ss，例如：13:30:00）',
  `duration_minutes` int NOT NULL DEFAULT 60 COMMENT '课程时长（分钟，例如：25表示25分钟，180表示3小时）',
  `enable_recording` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否录课（0：不录课；1：录课）',
  `on_stage` int DEFAULT NULL COMMENT '台上人数（People on Stage，可以上台互动的学生数量）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  `sort` int NOT NULL DEFAULT 999 COMMENT '排序（同一课程可能有多个时间段）',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  KEY `idx_course_id` (`course_id`),
  KEY `idx_teacher_id` (`teacher_id`),
  KEY `idx_week_day` (`week_day`),
  KEY `idx_status` (`status`),
  KEY `idx_course_weekday` (`course_id`, `week_day`, `status`),
  CONSTRAINT `fk_course_schedule_course` FOREIGN KEY (`course_id`) REFERENCES `edu_course` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_course_schedule_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程固定时间表';

-- 示例数据插入（假设课程ID=1，教师"李哲"ID=10）
-- INSERT INTO `edu_course_schedule` (`course_id`, `course_name`, `teacher_id`, `teacher_name`, `week_day`, `start_time`, `duration_minutes`, `enable_recording`, `on_stage`, `remark`, `create_user`)
-- VALUES (1, '优言绘本共读(K1-1)', 10, '李哲', 7, '13:30:00', 180, 1, 6, '每周日下午课程', 1);

-- ================================
-- 使用说明
-- ================================
-- 1. 执行此脚本将在数据库中创建 edu_course_schedule 表
-- 2. 如果表已存在，使用 CREATE TABLE IF NOT EXISTS 会跳过创建
-- 3. 外键约束要求 edu_course 和 edu_teacher 表必须先存在
-- 4. 取消注释最后的 INSERT 语句可插入示例数据

-- ================================
-- 删除表（如需重建）
-- ================================
-- DROP TABLE IF EXISTS `edu_course_schedule`;
