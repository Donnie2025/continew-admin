CREATE TABLE `edu_student` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `name` varchar(50) NOT NULL COMMENT '学生姓名',
  `agent_code` varchar(50) DEFAULT NULL COMMENT '所属代理商编码（关联 edu_agent.code）',
  `gender` varchar(10) DEFAULT 'male' COMMENT '性别（male-男 female-女）',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号码',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `register_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `agent_id` bigint(20) DEFAULT NULL COMMENT '所属代理的ID',
  `avatar` varchar(512) DEFAULT NULL COMMENT '头像地址',
  `openid` varchar(64) DEFAULT NULL COMMENT '微信openid',
  `unionid` varchar(64) DEFAULT NULL COMMENT '微信unionid',
  `nickname` varchar(50) DEFAULT NULL COMMENT '微信昵称',
  `country` varchar(50) DEFAULT NULL COMMENT '国家',
  `province` varchar(50) DEFAULT NULL COMMENT '省份',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(50) DEFAULT NULL COMMENT '最后登录IP',
  `remark` varchar(1024) DEFAULT NULL COMMENT '备注',
  `enable_recording` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许录课（0：不允许；1：允许）',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  `institution_id` bigint(20) NOT NULL COMMENT '所属机构ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_openid` (`openid`),
  KEY `idx_unionid` (`unionid`),
  CONSTRAINT `fk_student_institution` FOREIGN KEY (`institution_id`) REFERENCES `edu_institution` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生表';

ALTER TABLE `edu_student` AUTO_INCREMENT = 1;

CREATE TABLE `edu_teacher` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `name` varchar(50) NOT NULL COMMENT '教师姓名',
   `recv_name` varchar(50) DEFAULT NULL COMMENT '收款人姓名',
   `score`  int NOT NULL DEFAULT 5  COMMENT '评分',
   `tags` varchar(100) DEFAULT NULL COMMENT '标签',
  `gender` varchar(50) DEFAULT 'female' COMMENT '性别（male, female）',
  `is_show` tinyint DEFAULT '1' COMMENT '是否展示（ 1-展示, 2-不展示）',
  `is_fixed` tinyint DEFAULT '1' COMMENT '是否固定（ 1-固定, 2-不固定）',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号码',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(512) DEFAULT NULL COMMENT '头像地址',
  `audio_url` varchar(512) DEFAULT NULL COMMENT '音频地址',
  `video_url` varchar(512) DEFAULT NULL COMMENT '视频地址',
  `brief_intro` varchar(256) DEFAULT NULL COMMENT '简介',
  `description` varchar(1024) DEFAULT NULL COMMENT '描述',
  `group_name` varchar(100) DEFAULT NULL COMMENT '所属组',
  `capability` varchar(256) DEFAULT NULL COMMENT '教学能力标签（Hao-1对1, Group-1对多, ClassIn-ClassIn教室，逗号分隔）',
  `show_salary` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否在教师端展示工资（0：不展示；1：展示）',
  `sort`        int          NOT NULL DEFAULT 999        COMMENT '排序',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  `institution_id` bigint(20) NOT NULL COMMENT '所属机构ID',
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_teacher_institution` FOREIGN KEY (`institution_id`) REFERENCES `edu_institution` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师表';

CREATE TABLE `edu_teacher_payment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '教师ID',
  `teacher_name` varchar(100) DEFAULT NULL COMMENT '教师姓名（冗余字段）',
  `payment_channel` varchar(20) NOT NULL COMMENT '支付渠道（GCash、Maya、Bank）',
  `account_number` varchar(100) NOT NULL COMMENT '账号',
  `account_name` varchar(100) NOT NULL COMMENT '账户名',
  `qr_code` varchar(512) DEFAULT NULL COMMENT '收款二维码地址',
  `bank_name` varchar(100) DEFAULT NULL COMMENT '银行名称（当payment_channel为Bank时使用）',
  `rate` int DEFAULT '0' COMMENT '单价（从edu_teacher表迁移）',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；0：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  KEY `idx_teacher_id` (`teacher_id`),
  CONSTRAINT `fk_teacher_payment_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师收款信息表';

CREATE TABLE `edu_teacher_agent` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '教师ID',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '教师姓名（冗余字段）',
  `agent_code` varchar(50) NOT NULL COMMENT '代理商编码',
  `sort` int NOT NULL DEFAULT 999 COMMENT '排序',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；0：禁用）',
  `is_admin` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否为代理商管理员（0：否；1：是）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teacher_agent` (`teacher_id`, `agent_code`),
  KEY `idx_teacher_id` (`teacher_id`),
  KEY `idx_agent_code` (`agent_code`),
  KEY `idx_status` (`status`),
  KEY `idx_agent_admin_status` (`agent_code`, `is_admin`, `status`),
  KEY `idx_teacher_admin` (`teacher_id`, `is_admin`, `status`),
  CONSTRAINT `fk_teacher_agent_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_teacher_agent_agent` FOREIGN KEY (`agent_code`) REFERENCES `edu_agent` (`code`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师-代理商关联表';

CREATE TABLE `edu_slot` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '所属教师ID',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '教师名字',
  `start_date` varchar(8) NOT NULL COMMENT '开课日期（格式：YYYYMMDD）',
  `start_time` varchar(5) NOT NULL COMMENT '开课时间（格式：HH:MM）',
  `weekday` tinyint(1) NOT NULL COMMENT '星期几（1：周一；2：周二；3：周三；4：周四；5：周五；6：周六；7：周日）',
  `duration` int NOT NULL DEFAULT 25 COMMENT '课程时长（单位为分钟）',
  `is_online` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否在线教室（0：否；1：是）',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；0：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  `institution_id` bigint(20) COMMENT '所属机构ID',
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_course_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`),
  CONSTRAINT `fk_course_institution` FOREIGN KEY (`institution_id`) REFERENCES `edu_institution` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程表';

CREATE TABLE `edu_booking` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `slot_id` bigint(20) NOT NULL COMMENT '所属课程ID',
  `slot_date` varchar(8) NOT NULL COMMENT '开课日期（格式：YYYYMMDD）',
  `slot_time` varchar(5) NOT NULL COMMENT '开课时间（格式：HH:MM）',
  `student_id` bigint(20) NOT NULL COMMENT '所属学生ID',
  `student_name` varchar(50) NOT NULL COMMENT '所属学生姓名',
  `student_phone` varchar(20) NOT NULL COMMENT '学生手机号',
  `teacher_id` bigint(20) DEFAULT NULL COMMENT '教师ID',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '教师姓名',
  `account_id` bigint(20) DEFAULT NULL COMMENT '扣费课时账户ID',
  `card_id` bigint(20) DEFAULT NULL COMMENT '预约课包ID（快照）',
  `material_id` bigint(20) DEFAULT NULL COMMENT '预约教材ID',
  `material_name` varchar(100) DEFAULT NULL COMMENT '预约教材名字',
  `material_code` varchar(50) DEFAULT NULL COMMENT '预约教材编码',
  `material_level` varchar(50) DEFAULT NULL COMMENT '预约教材级别',
  `lesson_id` bigint(20) DEFAULT NULL COMMENT '课节ID',
  `lesson_name` varchar(100) DEFAULT NULL COMMENT '预约课节名字',
  `lesson_url` varchar(500) DEFAULT NULL COMMENT '预约课节链接',
  `remark` varchar(1024) DEFAULT NULL COMMENT '预约备注',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；0：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_booking_slot` FOREIGN KEY (`slot_id`) REFERENCES `edu_slot` (`id`),
  CONSTRAINT `fk_booking_student` FOREIGN KEY (`student_id`) REFERENCES `edu_student` (`id`),
  CONSTRAINT `fk_booking_account` FOREIGN KEY (`account_id`) REFERENCES `edu_account` (`id`),
  CONSTRAINT `fk_booking_card` FOREIGN KEY (`card_id`) REFERENCES `edu_card` (`id`),
  CONSTRAINT `fk_booking_lesson` FOREIGN KEY (`lesson_id`) REFERENCES `edu_material` (`id`),
  CONSTRAINT `fk_booking_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='预约表';

CREATE TABLE `edu_card` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `title` varchar(100) NOT NULL COMMENT '会员卡标题',
  `sub_title` varchar(200) DEFAULT NULL COMMENT '副标题',
  `description` varchar(500) DEFAULT NULL COMMENT '会员卡描述',
  `type` varchar(10) NOT NULL COMMENT '会员卡类型（TL:次卡有限期 TU:次卡无限期 BL:储蓄卡有限期 BU:储蓄卡无限期）',
  `init_times` int DEFAULT NULL COMMENT '初始次数',
  `init_days` int DEFAULT NULL COMMENT '初始有效天数',
  `init_balance` decimal(10,2) DEFAULT NULL COMMENT '初始余额',
  `price` decimal(10,2) DEFAULT NULL COMMENT '售卖价格',
  `sort` INT NOT NULL DEFAULT 999 COMMENT '排序字段，值越小排序越靠前',
  `institution_id` bigint(20) DEFAULT NULL COMMENT '所属机构ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；0：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会员卡模板表';

CREATE TABLE `edu_institution` (
   `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
   `code` varchar(20) NOT NULL COMMENT '机构编码',
   `name` varchar(100) NOT NULL COMMENT '机构名称',
   `sid` varchar(100) NOT NULL COMMENT '机构SID（ClassIn AppId）',
   `secret` varchar(100) NOT NULL COMMENT '机构SECRET（ClassIn AppSecret）',
   `is_active` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否激活（0：否；1：是），只能有一个机构处于激活状态',
   `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
   `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
   `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
   `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
   `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
   PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='机构表';

CREATE TABLE `edu_agent` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `code` varchar(50) NOT NULL COMMENT '机构编码（全表唯一）',
  `name` varchar(100) NOT NULL COMMENT '机构名称',
  `alias` varchar(100) DEFAULT NULL COMMENT '别名（内部系统标识）',
  `invite_code` varchar(50) DEFAULT NULL COMMENT '邀请码',
  `remark` varchar(1024) DEFAULT NULL COMMENT '备注',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`) COMMENT '机构编码唯一索引',
  UNIQUE KEY `uk_invite_code` (`invite_code`) COMMENT '邀请码唯一索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='销售代理机构表';

CREATE TABLE `edu_course` (
  `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `name` varchar(100) NOT NULL COMMENT '教室名称',
  `agent_code` varchar(50) DEFAULT NULL COMMENT '所属代理机构编码',
  `main_teacher_id` bigint(20) DEFAULT NULL COMMENT '班主任ID',
  `main_teacher_uid` varchar(50) DEFAULT NULL COMMENT 'Classin班主任ID',
  `course_unique` varchar(32) NOT NULL COMMENT '机构课程唯一标识',
  `course_uid` bigint(20) DEFAULT NULL     COMMENT 'classin教室ID',
  `course_setting_id` bigint(20) DEFAULT NULL  COMMENT '教室设置ID',
  `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
  `is_show`        tinyint(1)   NOT NULL DEFAULT 1 COMMENT '是否展示（1：展示；0：不展示）',
  `institution_id` bigint(20) COMMENT '所属机构ID',
  `material_id` bigint(20) DEFAULT NULL COMMENT '关联教材ID',
  `material_name` varchar(200) DEFAULT NULL COMMENT '关联教材名称',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20)   DEFAULT NULL                    COMMENT '创建人',
  `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
  PRIMARY KEY (`id`),
  KEY `idx_agent_code` (`agent_code`),
  CONSTRAINT `fk_course_agent` FOREIGN KEY (`agent_code`) REFERENCES `edu_agent` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='班级表';

-- ----------------------------
-- Table structure for edu_lesson
-- ----------------------------
CREATE TABLE `edu_lesson` (
  `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `course_uid` bigint DEFAULT NULL COMMENT 'ClassIn 课程ID（ClassIn 课堂必填，普通课节可空）',
  `activity_uid` bigint COMMENT 'ClassIn 活动ID',
  `class_uid` bigint COMMENT 'ClassIn 课堂ID',
  `unit_uid` bigint COMMENT '单元ID',
  `name` varchar(50) NOT NULL COMMENT '课堂活动名称',
  `agent_code` varchar(50) DEFAULT NULL COMMENT '所属代理机构编码',
  `teacher_id` bigint NOT NULL COMMENT '主讲教师ID',
  `teacher_uid` bigint DEFAULT NULL COMMENT '主讲教师UID（ClassIn 课堂必填，普通课节可空）',
  `teacher_name` varchar(100) NOT NULL COMMENT '主讲教师名称',
  `start_time` datetime NOT NULL COMMENT '活动开始时间',
  `duration` bigint NOT NULL COMMENT '课时分钟数',
  `seat_num` int DEFAULT 2 COMMENT '上台人数，包括主讲教师，范围是[1,13]',
  `record_state` tinyint DEFAULT 0 COMMENT '录制状态：0-不录制，1-录制',
  `live_state` tinyint COMMENT '直播状态：0-不开启网页直播，1-开启网页直播',
  `open_state` tinyint COMMENT '公开状态：0-不公开，1-公开',
  `unique_identity` varchar(64) COMMENT '课堂唯一标识',
  `live_url` varchar(255) COMMENT '课堂直播播放器地址',
  `rtmp_url` varchar(255) COMMENT 'RTMP协议的拉流地址',
  `hls_url` varchar(255) COMMENT 'HLS协议的拉流地址',
  `flv_url` varchar(255) COMMENT 'FLV协议的拉流地址',
  `status` tinyint DEFAULT 0 COMMENT '状态（1：启用；2：禁用；3：结课）',
  `create_user` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_user` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `material_id` bigint(20) DEFAULT NULL COMMENT '关联教材ID',
  `material_name` varchar(200) DEFAULT NULL COMMENT '关联教材名称',
  `folder_id` varchar(100) DEFAULT NULL COMMENT '云盘目录ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_course_id` (`course_id`) COMMENT '课程ID索引',
  KEY `idx_agent_code` (`agent_code`) COMMENT '代理商编码索引',
  KEY `idx_activity_uid` (`activity_uid`) COMMENT '活动ID索引',
  KEY `idx_start_time` (`start_time`) COMMENT '开始时间索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课节表（支持ClassIn课堂和普通课节）';

-- 课节订单表（费用管理）
CREATE TABLE `edu_lesson_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',

  -- 关联信息
  `lesson_id` bigint(20) NOT NULL COMMENT '课节ID',
  `agent_code` varchar(50) NOT NULL COMMENT '代理商编码',

  -- 订单信息
  `order_no` varchar(64) NOT NULL COMMENT '订单编号',
  `order_type` varchar(20) NOT NULL COMMENT '订单类型（initial:初次创建 supplement:补缴 refund:退款）',
  `fee` decimal(10,2) NOT NULL COMMENT '费用金额',

  -- 支付信息
  `payment_status` varchar(20) NOT NULL DEFAULT 'pending' COMMENT '支付状态（pending:待支付 paid:已支付 cancelled:已取消）',
  `payment_type` varchar(20) DEFAULT NULL COMMENT '支付类型（balance:余额扣款 offline:线下支付 free:免费）',
  `payment_time` datetime DEFAULT NULL COMMENT '支付时间',

  -- 交易关联
  `transaction_id` bigint(20) DEFAULT NULL COMMENT '关联交易记录ID',

  -- 备注
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',

  -- 审计字段
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_lesson_id` (`lesson_id`),
  KEY `idx_agent_code` (`agent_code`),
  KEY `idx_payment_status` (`payment_status`),
  KEY `idx_create_time` (`create_time`),
  CONSTRAINT `fk_lesson_order_lesson` FOREIGN KEY (`lesson_id`) REFERENCES `edu_lesson` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_lesson_order_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `edu_transaction` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课节订单表（费用管理）';

CREATE TABLE `classin_user` (
    `id`  bigint(20)   NOT NULL AUTO_INCREMENT     COMMENT 'ID',
    `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
    `user_type` tinyint NOT NULL DEFAULT 0 COMMENT '成员类型（0：不是成员；1：学生；2：老师）',
    `uid` varchar(50) DEFAULT NULL COMMENT 'Classin唯一映射关系',
    `password` varchar(100) DEFAULT NULL COMMENT '密码',
    `telephone` varchar(20) DEFAULT NULL COMMENT '手机号',
    `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
    `student_id` bigint(20) DEFAULT NULL COMMENT '关联学生ID',
    `teacher_id` bigint(20) DEFAULT NULL COMMENT '关联教师ID',
    `classin_institution_id` bigint(20) NOT NULL COMMENT '关联Classin机构ID',
    `status`         tinyint(1)   UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `create_user` bigint(20)   NOT NULL                    COMMENT '创建人',
    `update_user` bigint(20)   DEFAULT NULL                COMMENT '修改人',
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_classin_user_student` FOREIGN KEY (`student_id`) REFERENCES `edu_student` (`id`),
    CONSTRAINT `fk_classin_user_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`),
    CONSTRAINT `fk_classin_user_institution` FOREIGN KEY (`classin_institution_id`) REFERENCES `edu_institution` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='Classin用户表';

-- 通用账户表（支持学生、教师、代理商）
CREATE TABLE `edu_account` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_type` varchar(20) NOT NULL COMMENT '用户类型（student-学生 teacher-教师 agent-代理商 admin-管理员）',
  `user_id` varchar(50) NOT NULL COMMENT '用户ID（学生ID/教师ID/代理商编码）',
  `user_name` varchar(50) DEFAULT NULL COMMENT '用户姓名（快照）',
  `account_type` varchar(10) NOT NULL DEFAULT 'PAID'
    COMMENT '账户类型（PAID:正常购买 GIFT:赠送课时 LEAVE:请假课时 FREEZE:冻结账户 CLASSIN:教室账户）',
  `balance` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '当前余额（课时或金额）',
  `expire_date` date DEFAULT NULL COMMENT '到期日期（null 表示无限期）',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：正常；0：禁用）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_account_type` (`user_type`, `user_id`, `account_type`),
  INDEX `idx_user_type_id` (`user_type`, `user_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_expire_date` (`expire_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通用账户表（支持学生、教师、代理商）';

CREATE TABLE `edu_transaction` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `account_id` bigint(20) NOT NULL COMMENT '账户ID',
  `user_type` varchar(20) NOT NULL COMMENT '用户类型（student-学生 teacher-教师 agent-代理商 admin-管理员）',
  `user_id` varchar(50) NOT NULL COMMENT '用户ID（学生ID/教师ID/代理商编码）',
  `user_name` varchar(50) DEFAULT NULL COMMENT '用户姓名（快照）',
  `card_title` varchar(100) DEFAULT NULL COMMENT '购买的课包名称（快照）',
  `trans_type` varchar(32) NOT NULL COMMENT '交易类型（bind:首次购买 recharge:续费充值 consume:上课消费 refund:退款 expire:到期清零 adjust:人工调整 cancel:取消预约 agent_recharge:代理商充值 agent_consume:代理商消费 agent_refund:代理商退款）',
  `direction` char(1) NOT NULL DEFAULT 'C' COMMENT '借贷方向（C=Credit入账/增加余额, D=Debit出账/减少余额）',
  `amount` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '变动数量（始终为正数，direction 标明方向）',
  `balance` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '交易后余额快照',
  `cash_amount` decimal(10,2) DEFAULT NULL COMMENT '实际现金金额（购买/退款时）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名',
  PRIMARY KEY (`id`),
  INDEX `idx_account_id` (`account_id`),
  INDEX `idx_user_type_id` (`user_type`, `user_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_trans_type` (`trans_type`),
  INDEX `idx_create_time` (`create_time`),
  CONSTRAINT `fk_transaction_account` FOREIGN KEY (`account_id`) REFERENCES `edu_account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通用账户交易流水表（支持学生、教师、代理商）';

-- 订单表
CREATE TABLE `edu_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `order_no` varchar(64) NOT NULL COMMENT '订单编号',
  `student_id` bigint(20) NOT NULL COMMENT '学生ID',
  `student_name` varchar(50) DEFAULT NULL COMMENT '学生姓名（快照）',
  `card_id` bigint(20) NOT NULL COMMENT '课包ID',
  `card_title` varchar(100) NOT NULL COMMENT '课包名称（快照）',
  `order_price` decimal(10,2) NOT NULL COMMENT '订单金额',
  `payment_type` varchar(20) NOT NULL COMMENT '支付方式（wechat:微信支付, alipay:支付宝）',
  `order_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '订单状态（PENDING:待确认, COMPLETED:已完成, CANCELLED:已取消）',
  `account_id` bigint(20) DEFAULT NULL COMMENT '关联的课时账户ID（完成后充入余额）',
  `payment_time` datetime DEFAULT NULL COMMENT '支付时间',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `institution_id` bigint(20) DEFAULT NULL COMMENT '所属机构ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  INDEX `idx_student_id` (`student_id`),
  INDEX `idx_card_id` (`card_id`),
  INDEX `idx_account_id` (`account_id`),
  INDEX `idx_order_status` (`order_status`),
  INDEX `idx_create_time` (`create_time`),
  CONSTRAINT `fk_order_student` FOREIGN KEY (`student_id`) REFERENCES `edu_student` (`id`),
  CONSTRAINT `fk_order_card` FOREIGN KEY (`card_id`) REFERENCES `edu_card` (`id`),
  CONSTRAINT `fk_order_account` FOREIGN KEY (`account_id`) REFERENCES `edu_account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课包订单表';

CREATE TABLE `edu_salary` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `teacher_id` bigint(20) NOT NULL COMMENT '教师ID',
  `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名',
  `recv_name` varchar(50) DEFAULT NULL COMMENT '收款人姓名',
  `start_date` date NOT NULL COMMENT '起始日期',
  `end_date` date NOT NULL COMMENT '结束日期',
  `course_count` int NOT NULL DEFAULT 0 COMMENT '课程总数',
  `course_amount` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '课程总金额',
  `deduction_amount` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '扣款金额',
  `tip_amount` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '小费金额',
  `final_amount` decimal(10,2) NOT NULL DEFAULT 0 COMMENT '最终支付金额',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：失效；1：生效）',
  `is_settled` tinyint(1) UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否结算（0：未结算；1：已结算）',
  `rate` int NOT NULL DEFAULT 0 COMMENT '单价',
  `group_name` varchar(100) DEFAULT NULL COMMENT '所属组',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_teacher_salary_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师工资表';

CREATE TABLE `edu_course_teacher` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `course_id` bigint(20) DEFAULT NULL COMMENT '教室ID',
  `course_name` varchar(100) NOT NULL COMMENT '教室名称',
  `teacher_id` bigint(20) DEFAULT NULL COMMENT '老师ID',
  `teacher_name` varchar(100) NOT NULL COMMENT '老师名称',
  `teacher_uid` varchar(50) DEFAULT NULL COMMENT 'Vendor老师ID',
  `status` tinyint(1) unsigned NOT NULL DEFAULT '1' COMMENT '状态（1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COMMENT='班级老师关联表';

CREATE TABLE `edu_course_student` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `course_id` bigint(20) DEFAULT NULL COMMENT '教室ID',
  `course_name` varchar(100) NOT NULL COMMENT '教室名称',
  `student_id` bigint(20) DEFAULT NULL COMMENT '学生ID',
  `student_name` varchar(100) NOT NULL COMMENT '学生名称',
  `student_uid` varchar(50) DEFAULT NULL COMMENT 'Vendor学生ID',
  `status` tinyint(1) unsigned NOT NULL DEFAULT '1' COMMENT '状态（1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COMMENT='班级学生关联表';

-- 学生密码错误记录表
CREATE TABLE `edu_credential` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID（关联edu_teacher.id或edu_student.id）',
  `user_type` varchar(20) NOT NULL COMMENT '用户类型（teacher-教师, student-学生）',
  `phone` varchar(20) NOT NULL COMMENT '手机号码',
  `password` varchar(255) NOT NULL COMMENT '登录密码（BCrypt加密）',
  `credential_type` varchar(20) NOT NULL DEFAULT 'phone' COMMENT '凭证类型（phone，email等）',
  `is_active` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用（0-禁用 1-启用）',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `password_updated_time` datetime DEFAULT NULL COMMENT '密码最后更新时间',
  `error_count` int NOT NULL DEFAULT '0' COMMENT '密码错误次数',
  `last_error_time` datetime DEFAULT NULL COMMENT '最后错误时间',
  `freeze_until` datetime DEFAULT NULL COMMENT '冻结到期时间',
  `is_frozen` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否冻结（0-否 1-是）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_credential` (`user_id`, `user_type`, `credential_type`),
  UNIQUE KEY `uk_phone_user_type` (`phone`, `user_type`),
  KEY `idx_phone` (`phone`),
  KEY `idx_user_type` (`user_type`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_credential_type` (`credential_type`),
  KEY `idx_is_active` (`is_active`),
  KEY `idx_freeze_until` (`freeze_until`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='凭证表';

-- ================================
-- 固定课功能相关表结构设计
-- 说明：支持老师开设固定课，学生预约固定课的完整功能
-- ================================

-- 1. 固定课主表 (edu_fixed)
CREATE TABLE `edu_fixed` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `teacher_id` bigint NOT NULL COMMENT '教师ID，关联edu_teacher表',
    `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名（冗余字段）',
    `duration_minutes` int NOT NULL DEFAULT '25' COMMENT '课程时长（分钟）',
    `max_students` int NOT NULL DEFAULT '1' COMMENT '最大学生数',
    
    -- 每周重复规则（简化）
    `week_day` tinyint NOT NULL COMMENT '星期几：1-周一，2-周二，3-周三，4-周四，5-周五，6-周六，7-周日',
    `start_time` varchar(5) NOT NULL COMMENT '开始时间（HH:MM格式）',
    
    -- 状态和管理字段
    `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    `create_user` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_user` bigint DEFAULT NULL COMMENT '修改人', 
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    
    PRIMARY KEY (`id`),
    KEY `idx_teacher_id` (`teacher_id`),
    KEY `idx_status` (`status`),
    KEY `idx_week_time` (`week_day`, `start_time`),
    KEY `idx_teacher_name` (`teacher_name`),
    CONSTRAINT `fk_fixed_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='固定课主表';

-- 2. 固定课预约表 (edu_fixed_booking)
CREATE TABLE `edu_fixed_booking` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `fixed_id` bigint NOT NULL COMMENT '固定课ID，关联edu_fixed表',
    `student_id` bigint NOT NULL COMMENT '学生ID，关联edu_student表',
    `student_name` varchar(50) NOT NULL COMMENT '学生姓名（冗余字段）',
    `student_phone` varchar(20) DEFAULT NULL COMMENT '学生手机号（冗余字段）',
    `teacher_id` bigint NOT NULL COMMENT '教师ID，关联edu_teacher表（冗余字段，便于查询）',
    `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名（冗余字段）',
    
    -- 固定课时间信息（冗余字段，便于查询）
    `week_day` tinyint NOT NULL COMMENT '星期几：1-周一，2-周二，3-周三，4-周四，5-周五，6-周六，7-周日',
    `start_time` varchar(5) NOT NULL COMMENT '开始时间（HH:MM格式）',
    `duration_minutes` int NOT NULL DEFAULT '25' COMMENT '课程时长（分钟）',
    
    -- 状态和管理字段
    `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    
    -- 管理字段
    `create_user` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_user` bigint DEFAULT NULL COMMENT '修改人',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fixed_student` (`fixed_id`, `student_id`),
    KEY `idx_student_id` (`student_id`),
    KEY `idx_teacher_id` (`teacher_id`),
    KEY `idx_status` (`status`),
    KEY `idx_student_name` (`student_name`),
    KEY `idx_teacher_name` (`teacher_name`),
    KEY `idx_week_time` (`week_day`, `start_time`),
    CONSTRAINT `fk_fixed_booking_fixed` FOREIGN KEY (`fixed_id`) REFERENCES `edu_fixed` (`id`),
    CONSTRAINT `fk_fixed_booking_student` FOREIGN KEY (`student_id`) REFERENCES `edu_student` (`id`),
    CONSTRAINT `fk_fixed_booking_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='固定课预约表';

-- 3. 固定课操作记录表 (edu_fixed_log)
CREATE TABLE `edu_fixed_log` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `fixed_id` bigint NOT NULL COMMENT '固定课ID',
    `student_id` bigint DEFAULT NULL COMMENT '学生ID',
    `student_name` varchar(50) DEFAULT NULL COMMENT '学生姓名（冗余字段）',
    `teacher_id` bigint NOT NULL COMMENT '教师ID',
    `teacher_name` varchar(50) NOT NULL COMMENT '教师姓名（冗余字段）',

    -- 操作信息（简化）
    `op_type` tinyint NOT NULL COMMENT '操作类型：1-预约，2-取消',
    `op_desc` varchar(200) NOT NULL COMMENT '操作描述',

    -- 时间信息
    `op_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `op_user` bigint DEFAULT NULL COMMENT '操作人ID',
    `op_user_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名（冗余字段）',

    -- 审计字段（BaseDO继承的字段）
    `create_user` bigint DEFAULT NULL COMMENT '创建人',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_user` bigint DEFAULT NULL COMMENT '修改人',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    KEY `idx_fixed_id` (`fixed_id`),
    KEY `idx_student_id` (`student_id`),
    KEY `idx_teacher_id` (`teacher_id`),
    KEY `idx_op_type` (`op_type`),
    KEY `idx_op_time` (`op_time`),
    KEY `idx_student_name` (`student_name`),
    KEY `idx_teacher_name` (`teacher_name`),
    KEY `idx_op_user_name` (`op_user_name`),
    CONSTRAINT `fk_fixed_log_fixed` FOREIGN KEY (`fixed_id`) REFERENCES `edu_fixed` (`id`),
    CONSTRAINT `fk_fixed_log_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='固定课操作记录表';

-- ================================
-- 支付渠道表
-- 用途：会员卡详情页点击"立即购买"时，根据该表配置展示支付方式
-- ================================

CREATE TABLE `edu_payment_channel` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `channel_code` varchar(50) NOT NULL COMMENT '渠道编码（alipay-支付宝 wechat-微信）',
  `channel_name` varchar(50) NOT NULL COMMENT '渠道名称（支付宝、微信）',
  `payment_type` varchar(20) NOT NULL COMMENT '支付类型（online-在线支付 qrcode-扫码支付 offline-线下支付）',
  `qrcode_image` varchar(512) DEFAULT NULL COMMENT '收款二维码图片地址（仅支付类型为qrcode时有值）',
  `description` varchar(500) DEFAULT NULL COMMENT '支付说明',
  `sort` int NOT NULL DEFAULT 999 COMMENT '排序字段，值越小排序越靠前',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：启用；2：禁用）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  KEY `idx_channel_code` (`channel_code`),
  KEY `idx_payment_type` (`payment_type`),
  KEY `idx_sort` (`sort`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='支付渠道配置表';

-- 插入示例数据
INSERT INTO `edu_payment_channel`
  (`channel_code`, `channel_name`, `payment_type`, `qrcode_image`, `description`, `sort`, `status`, `create_user`)
VALUES
  ('wechat', '微信', 'online', NULL, '微信在线支付', 1, 1, 1),
  ('alipay', '支付宝', 'online', NULL, '支付宝在线支付', 2, 1, 1),
  ('wechat', '微信', 'qrcode', '/payment/wechat_qrcode.png', '微信扫码支付', 3, 1, 1),
  ('alipay', '支付宝', 'qrcode', '/payment/alipay_qrcode.png', '支付宝扫码支付', 4, 1, 1),
  ('offline', '线下支付', 'offline', NULL, '线下转账或现金支付', 5, 1, 1);

-- ================================
-- 收藏功能表
-- 用途：支持学生收藏教师、教材等资源
-- ================================
CREATE TABLE `edu_favorite` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_id` bigint(20) NOT NULL COMMENT '学生ID，关联edu_student表',
  `resource_type` varchar(20) NOT NULL COMMENT '资源类型（teacher-教师, material-教材）',
  `resource_id` bigint(20) NOT NULL COMMENT '资源ID（教师ID或教材ID）',
  `resource_name` varchar(100) DEFAULT NULL COMMENT '资源名称（教师姓名或教材名称）',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（1：有效；0：已取消）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（收藏时间）',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) DEFAULT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_resource` (`student_id`, `resource_type`, `resource_id`),
  KEY `idx_student_id` (`student_id`),
  KEY `idx_resource_type` (`resource_type`),
  KEY `idx_resource_id` (`resource_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_student_type_status` (`student_id`, `resource_type`, `status`),
  CONSTRAINT `fk_favorite_student` FOREIGN KEY (`student_id`) REFERENCES `edu_student` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生收藏表';

-- ================================
-- 课程固定时间表
-- 用途：记录每个课程的固定上课时间安排
-- 示例：某课程每周日下午1点半上课，每节课3小时，需要录课，上台人数6人
-- ================================
CREATE TABLE `edu_course_schedule` (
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