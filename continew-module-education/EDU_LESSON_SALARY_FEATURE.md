# edu_lesson 薪资计算功能说明

## 功能概述

在原有薪资批量导入功能的基础上，新增对 **Yham** 和 **Mae** 两位教师基于 `edu_lesson` 表实际课时数的额外薪资计算。

## 计算规则

### 特殊单价配置
- **Yham**: 每节 edu_lesson 课程 = **100**
- **Mae**: 每节 edu_lesson 课程 = **120**

### 统计条件
从 `edu_lesson` 表查询满足以下条件的课程记录：
- `teacher_name` IN ('Yham', 'Mae')
- `start_time` 在薪资周期日期范围内（与批量导入的日期范围一致）
- `status = 3`（仅统计已结课的课程）

### 薪资叠加逻辑
额外薪资 = edu_lesson 课程数量 × 特定单价

最终薪资构成（以 Mae 为例）：
```
1. 基础薪资（从批量导入文本数据计算）
   + 导入的课程数量 × 教师单价（edu_teacher.rate）

2. + Mae 组特殊奖励（原有规则）
   + Mae 组成员的总课时数 × 5

3. + edu_lesson 额外薪资（新增规则）
   + edu_lesson 表中的实际课时数 × 120

4. - 扣款金额

5. + 小费（根据最终 course_amount 自动计算）

= 最终支付金额（final_amount）
```

## 代码实现

### 1. LessonMapper.java
新增统计方法：
```java
@Select("<script>..." +
        "SELECT teacher_id, teacher_name, COUNT(*) as course_count " +
        "FROM edu_lesson " +
        "WHERE teacher_name IN <foreach>... " +
        "AND DATE(start_time) BETWEEN #{startDate} AND #{endDate} " +
        "AND status = 3 " +
        "GROUP BY teacher_id, teacher_name" +
        "</script>")
List<Map<String, Object>> countLessonsByTeachers(
    @Param("teacherNames") List<String> teacherNames,
    @Param("startDate") LocalDate startDate,
    @Param("endDate") LocalDate endDate
);
```

### 2. SalaryServiceImpl.java
新增 `applyLessonBasedBonusRule()` 方法：
- 统计 Yham 和 Mae 的 edu_lesson 课时数
- 按特定单价计算额外薪资
- 叠加到现有薪资记录的 `course_amount`
- 重新计算小费和最终金额
- 更新数据库

### 3. 执行时机
在 `batchImport()` 方法中，执行顺序：
1. 处理批量导入的文本数据（教师名\t课程数量）
2. 应用 Mae 组特殊规则（`applyMaeBonusRule`）
3. **应用 edu_lesson 额外薪资规则**（`applyLessonBasedBonusRule`）← 新增
4. 返回导入结果

## 使用方式

### 批量导入薪资时自动计算
无需修改现有操作流程。在使用薪资批量导入功能时，系统会自动：
1. 导入文本数据中的课程数量
2. 自动统计 Yham 和 Mae 在 edu_lesson 中的实际课时数
3. 将两部分薪资叠加
4. 计算小费和最终金额

### API 调用示例
```http
POST /api/salary/batch-import
Content-Type: application/json

{
  "startDate": "2024-01-01",
  "endDate": "2024-01-07",
  "importData": "Teacher1\t10\nTeacher2\t15\nYham\t8\nMae\t12"
}
```

### 执行结果
- Yham 的薪资 = (导入的 8 节课 × 教师单价) + (edu_lesson 统计的课时数 × 100) + 小费
- Mae 的薪资 = (导入的 12 节课 × 教师单价) + (Mae组奖励) + (edu_lesson 统计的课时数 × 120) + 小费

## 日志输出示例

```
[INFO] edu_lesson 特殊规则：开始处理 2 位教师的课时数据
[INFO] edu_lesson 特殊规则：教师[Yham]课时数=15，单价=100，额外薪资=1500
[INFO] 更新教师 Yham 薪资记录，原金额=2400，edu_lesson 额外薪资=1500，新总金额=3900
[INFO] edu_lesson 特殊规则：教师[Mae]课时数=20，单价=120，额外薪资=2400
[INFO] 更新教师 Mae 薪资记录，原金额=3600，edu_lesson 额外薪资=2400，新总金额=6000
[INFO] edu_lesson 特殊规则处理完成
```

## 注意事项

1. **数据一致性**
   - edu_lesson 统计仅包含 `status=3`（已结课）的课程
   - 与批量导入使用相同的日期范围

2. **小费重新计算**
   - 叠加 edu_lesson 额外薪资后，小费会基于新的总金额重新计算
   - 可能导致小费档位变化（如从 ₱10 升至 ₱20）

3. **异常处理**
   - 如果 edu_lesson 统计失败，不会影响批量导入的其他教师
   - 错误信息会记录到日志，但不会中断整个导入流程

4. **扩展性**
   - 如需为其他教师添加类似规则，修改 `teacherRates` Map 即可：
   ```java
   Map<String, Integer> teacherRates = Map.of(
       "Yham", 100,
       "Mae", 120,
       "NewTeacher", 150  // 新增教师
   );
   ```

## 测试建议

1. **单元测试场景**
   - Yham 有 edu_lesson 数据：验证额外薪资叠加
   - Mae 有 edu_lesson 数据：验证与组奖励同时叠加
   - edu_lesson 为空：验证不影响原有计算
   - 已结算薪资：验证不会修改

2. **集成测试场景**
   - 完整批量导入流程
   - 日期范围筛选正确性
   - 小费重新计算正确性
   - 最终金额计算准确性

## 修改的文件

```
continew-module-education/
├── src/main/java/top/continew/admin/education/
│   ├── mapper/
│   │   └── LessonMapper.java          (新增统计方法)
│   └── service/impl/
│       └── SalaryServiceImpl.java     (新增处理逻辑)
```

## 版本信息

- **实现日期**: 2024-11-18
- **需求来源**: 薪资管理功能增强
- **影响范围**: 仅 Yham 和 Mae 两位教师
