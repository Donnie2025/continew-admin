-- ========================================
-- 数据库迁移脚本：移除挂账功能，CASH改为CLASSIN
-- 创建时间：2026-11-24
-- 说明：本脚本用于将现有数据库结构更新为新版本
-- ========================================

-- ========================================
-- 第一部分：edu_lesson_order 表修改
-- 移除挂账相关字段和索引
-- ========================================

-- 1. 删除 is_credit 索引（如果存在）
ALTER TABLE `edu_lesson_order`
DROP INDEX IF EXISTS `idx_is_credit`;

-- 2. 删除 is_credit 字段（如果存在）
ALTER TABLE `edu_lesson_order`
DROP COLUMN IF EXISTS `is_credit`;

-- 3. 删除 credit_settle_time 字段（如果存在）
ALTER TABLE `edu_lesson_order`
DROP COLUMN IF EXISTS `credit_settle_time`;

-- 4. 更新 payment_type 字段注释（移除 credit 选项）
ALTER TABLE `edu_lesson_order`
MODIFY COLUMN `payment_type` varchar(20) DEFAULT NULL
COMMENT '支付类型（balance:余额扣款 offline:线下支付 free:免费）';


-- ========================================
-- 第二部分：edu_account 表修改
-- 更新账户类型注释（CASH改为CLASSIN）
-- ========================================

-- 5. 更新 account_type 字段注释
ALTER TABLE `edu_account`
MODIFY COLUMN `account_type` varchar(10) NOT NULL DEFAULT 'PAID'
COMMENT '账户类型（PAID:正常购买 GIFT:赠送课时 LEAVE:请假课时 FREEZE:冻结账户 CLASSIN:教室账户）';


-- ========================================
-- 第三部分：数据迁移（可选）
-- 如果有历史数据需要清理
-- ========================================

-- 6. 删除所有 payment_type = 'credit' 的订单记录（慎用！）
-- 注意：此操作不可逆，建议先备份数据
-- DELETE FROM `edu_lesson_order` WHERE `payment_type` = 'credit';

-- 7. 更新 account_type 从 'CASH' 到 'CLASSIN'（如果有现有数据）
UPDATE `edu_account`
SET `account_type` = 'CLASSIN'
WHERE `account_type` = 'CASH';

-- 8. 更新交易类型名称（booking_consume → agent_consume）
UPDATE `edu_transaction`
SET `trans_type` = 'agent_consume'
WHERE `trans_type` = 'booking_consume';

-- 9. 更新交易类型名称（booking_refund → agent_refund）
UPDATE `edu_transaction`
SET `trans_type` = 'agent_refund'
WHERE `trans_type` = 'booking_refund';

-- 10. 更新 trans_type 字段注释
ALTER TABLE `edu_transaction`
MODIFY COLUMN `trans_type` varchar(32) NOT NULL
COMMENT '交易类型（bind:首次购买 recharge:续费充值 consume:上课消费 refund:退款 expire:到期清零 adjust:人工调整 cancel:取消预约 agent_recharge:代理商充值 agent_consume:代理商消费 agent_refund:代理商退款）';


-- ========================================
-- 验证语句（执行完成后运行以验证修改）
-- ========================================

-- 验证 edu_lesson_order 表结构
SHOW CREATE TABLE `edu_lesson_order`;

-- 验证 edu_account 表结构
SHOW CREATE TABLE `edu_account`;

-- 验证 edu_transaction 表结构
SHOW CREATE TABLE `edu_transaction`;

-- 检查是否还有 CASH 类型的账户
SELECT COUNT(*) as cash_account_count
FROM `edu_account`
WHERE `account_type` = 'CASH';

-- 检查是否还有 credit 类型的订单
SELECT COUNT(*) as credit_order_count
FROM `edu_lesson_order`
WHERE `payment_type` = 'credit';

-- 检查是否还有旧的交易类型
SELECT COUNT(*) as old_booking_count
FROM `edu_transaction`
WHERE `trans_type` IN ('booking_consume', 'booking_refund');

-- 检查新的交易类型数量
SELECT trans_type, COUNT(*) as count
FROM `edu_transaction`
WHERE `trans_type` IN ('agent_consume', 'agent_refund')
GROUP BY trans_type;


-- ========================================
-- 回滚语句（如需回滚，请使用以下语句）
-- ========================================

/*
-- 回滚步骤1：恢复 edu_lesson_order 挂账字段
ALTER TABLE `edu_lesson_order`
ADD COLUMN `is_credit` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否挂账（0:否 1:是）' AFTER `transaction_id`;

ALTER TABLE `edu_lesson_order`
ADD COLUMN `credit_settle_time` datetime DEFAULT NULL COMMENT '挂账结算时间' AFTER `is_credit`;

ALTER TABLE `edu_lesson_order`
ADD INDEX `idx_is_credit` (`is_credit`);

-- 回滚步骤2：恢复 payment_type 注释
ALTER TABLE `edu_lesson_order`
MODIFY COLUMN `payment_type` varchar(20) DEFAULT NULL
COMMENT '支付类型（balance:余额扣款 credit:挂账 offline:线下支付 free:免费）';

-- 回滚步骤3：恢复 account_type 注释
ALTER TABLE `edu_account`
MODIFY COLUMN `account_type` varchar(10) NOT NULL DEFAULT 'PAID'
COMMENT '账户类型（PAID:正常购买 GIFT:赠送课时 LEAVE:请假课时 FREEZE:冻结账户 CASH:现金账户）';

-- 回滚步骤4：恢复数据
UPDATE `edu_account`
SET `account_type` = 'CASH'
WHERE `account_type` = 'CLASSIN';

-- 回滚步骤5：恢复交易类型
UPDATE `edu_transaction`
SET `trans_type` = 'booking_consume'
WHERE `trans_type` = 'agent_consume';

UPDATE `edu_transaction`
SET `trans_type` = 'booking_refund'
WHERE `trans_type` = 'agent_refund';

-- 回滚步骤6：恢复 trans_type 注释
ALTER TABLE `edu_transaction`
MODIFY COLUMN `trans_type` varchar(32) NOT NULL
COMMENT '交易类型（bind:首次购买 recharge:续费充值 consume:上课消费 refund:退款 expire:到期清零 adjust:人工调整 cancel:取消预约 agent_recharge:代理商充值 booking_consume:预约教室 booking_refund:预约退款）';
*/
