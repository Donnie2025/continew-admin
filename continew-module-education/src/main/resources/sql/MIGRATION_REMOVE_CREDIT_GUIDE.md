# 数据库迁移执行指南

## 迁移目标

1. **edu_lesson_order 表**：移除挂账相关字段（`is_credit`, `credit_settle_time`）和索引
2. **edu_account 表**：账户类型从 CASH（现金账户）改为 CLASSIN（教室账户）

## 迁移文件位置

```
continew-admin/continew-module-education/src/main/resources/sql/migration_remove_credit.sql
```

## 执行前准备

### 1. 备份数据库

**重要：执行任何数据库修改前，请务必备份！**

```bash
# 备份整个数据库
mysqldump -u root -p continew_admin > backup_$(date +%Y%m%d_%H%M%S).sql

# 或只备份相关表
mysqldump -u root -p continew_admin edu_lesson_order edu_account > backup_tables_$(date +%Y%m%d_%H%M%S).sql
```

### 2. 检查受影响的数据

在执行迁移前，先查看有多少数据会受到影响：

```sql
-- 检查是否有使用 CASH 账户类型的记录
SELECT COUNT(*) FROM edu_account WHERE account_type = 'CASH';

-- 检查是否有挂账订单
SELECT COUNT(*) FROM edu_lesson_order WHERE payment_type = 'credit';

-- 检查是否有 is_credit 字段
SHOW COLUMNS FROM edu_lesson_order LIKE 'is_credit';
```

## 执行步骤

### 方式一：使用 MySQL 命令行

```bash
# 连接到数据库
mysql -u root -p continew_admin

# 执行迁移脚本
source /path/to/continew-admin/continew-module-education/src/main/resources/sql/migration_remove_credit.sql
```

### 方式二：使用 Navicat/DBeaver 等工具

1. 打开数据库工具
2. 连接到 `continew_admin` 数据库
3. 打开 `migration_remove_credit.sql` 文件
4. **逐步执行**每个 ALTER 语句（推荐）或一次性执行全部
5. 查看执行结果

### 方式三：分步执行（推荐用于生产环境）

建议在生产环境中**逐条执行**，每条执行后确认结果：

```sql
-- 第1步：删除索引
ALTER TABLE `edu_lesson_order` DROP INDEX IF EXISTS `idx_is_credit`;
-- 确认执行成功

-- 第2步：删除 is_credit 字段
ALTER TABLE `edu_lesson_order` DROP COLUMN IF EXISTS `is_credit`;
-- 确认执行成功

-- 第3步：删除 credit_settle_time 字段
ALTER TABLE `edu_lesson_order` DROP COLUMN IF EXISTS `credit_settle_time`;
-- 确认执行成功

-- 第4步：更新 payment_type 注释
ALTER TABLE `edu_lesson_order`
MODIFY COLUMN `payment_type` varchar(20) DEFAULT NULL
COMMENT '支付类型（balance:余额扣款 offline:线下支付 free:免费）';
-- 确认执行成功

-- 第5步：更新 account_type 注释
ALTER TABLE `edu_account`
MODIFY COLUMN `account_type` varchar(10) NOT NULL DEFAULT 'PAID'
COMMENT '账户类型（PAID:正常购买 GIFT:赠送课时 LEAVE:请假课时 FREEZE:冻结账户 CLASSIN:教室账户）';
-- 确认执行成功

-- 第6步：数据迁移（将 CASH 改为 CLASSIN）
UPDATE `edu_account` SET `account_type` = 'CLASSIN' WHERE `account_type` = 'CASH';
-- 检查影响的行数
```

## 执行后验证

执行迁移脚本中的验证语句：

```sql
-- 1. 验证 edu_lesson_order 表结构
SHOW CREATE TABLE `edu_lesson_order`;
-- 应该看不到 is_credit 和 credit_settle_time 字段

-- 2. 验证 edu_account 表结构
SHOW CREATE TABLE `edu_account`;
-- account_type 注释应包含 CLASSIN

-- 3. 确认没有 CASH 账户
SELECT COUNT(*) as cash_account_count FROM `edu_account` WHERE `account_type` = 'CASH';
-- 应该返回 0

-- 4. 确认没有 credit 订单
SELECT COUNT(*) as credit_order_count FROM `edu_lesson_order` WHERE `payment_type` = 'credit';
-- 应该返回 0 或可接受的数量

-- 5. 查看 CLASSIN 账户
SELECT * FROM `edu_account` WHERE `account_type` = 'CLASSIN';
```

## 注意事项

### 1. 关于挂账订单数据

如果数据库中存在 `payment_type = 'credit'` 的历史订单记录：

**选项A：保留历史记录（推荐）**
- 保持这些记录不动
- 应用层代码中不再创建新的 credit 类型订单
- 历史数据仅作为归档

**选项B：删除历史记录（慎用）**
```sql
-- 警告：此操作不可逆！
DELETE FROM `edu_lesson_order` WHERE `payment_type` = 'credit';
```

### 2. 关于 account_type 更新

脚本会自动将所有 `account_type = 'CASH'` 的记录更新为 `'CLASSIN'`。

如果您的数据库尚未使用 CASH 类型，此步骤不会影响任何数据。

### 3. 应用代码同步更新

迁移完成后，需要更新应用代码中的枚举类：

**必须修改的文件：**
1. `AccountTypeEnum.java` - 添加 CLASSIN
2. `TransactionTypeEnum.java` - 添加代理商相关类型
3. `PaymentTypeEnum.java` - 创建新枚举，移除 CREDIT
4. `OrderTypeEnum.java` - 创建新枚举

## 回滚方案

如果迁移后发现问题，可以使用脚本底部的回滚语句：

```sql
-- 1. 恢复字段
ALTER TABLE `edu_lesson_order`
ADD COLUMN `is_credit` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否挂账（0:否 1:是）' AFTER `transaction_id`;

ALTER TABLE `edu_lesson_order`
ADD COLUMN `credit_settle_time` datetime DEFAULT NULL COMMENT '挂账结算时间' AFTER `is_credit`;

ALTER TABLE `edu_lesson_order`
ADD INDEX `idx_is_credit` (`is_credit`);

-- 2. 恢复注释
ALTER TABLE `edu_lesson_order`
MODIFY COLUMN `payment_type` varchar(20) DEFAULT NULL
COMMENT '支付类型（balance:余额扣款 credit:挂账 offline:线下支付 free:免费）';

ALTER TABLE `edu_account`
MODIFY COLUMN `account_type` varchar(10) NOT NULL DEFAULT 'PAID'
COMMENT '账户类型（PAID:正常购买 GIFT:赠送课时 LEAVE:请假课时 FREEZE:冻结账户 CASH:现金账户）';

-- 3. 恢复数据
UPDATE `edu_account` SET `account_type` = 'CASH' WHERE `account_type` = 'CLASSIN';
```

## 执行时机建议

**开发环境：** 随时可以执行

**生产环境：** 
- 建议在业务低峰期执行
- 预计执行时间：< 1分钟（取决于数据量）
- 建议维护窗口：5-10分钟

## 常见问题

### Q1: 执行时报错 "Unknown column 'is_credit'"
**A:** 说明表中本来就没有这个字段，可以忽略此错误，继续执行后续语句。

### Q2: 是否需要停止应用服务？
**A:** 
- ALTER TABLE 语句会锁表，建议停止应用或在低峰期执行
- 如果表数据量小（< 10万行），锁定时间很短，可以不停服

### Q3: 数据迁移会影响现有功能吗？
**A:** 
- 移除挂账字段：不会影响，前提是应用代码已更新
- CASH → CLASSIN：只是名称变更，功能逻辑不变

## 检查清单

执行前：
- [ ] 已备份数据库
- [ ] 已检查受影响的数据量
- [ ] 已阅读迁移脚本内容
- [ ] 已确认执行时机（低峰期）
- [ ] 已通知相关人员

执行后：
- [ ] 验证表结构正确
- [ ] 验证数据迁移成功
- [ ] 应用代码已更新枚举类
- [ ] 应用服务正常启动
- [ ] 功能测试通过

---

**迁移脚本版本：** v1.0  
**创建日期：** 2026-11-24  
**适用版本：** continew-admin 3.7.0+
