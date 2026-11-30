/*
 * Copyright (c) 2022-present Charles7c Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package top.continew.admin.education.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import top.continew.starter.extension.crud.model.query.PageQuery;
import top.continew.starter.extension.crud.model.resp.PageResp;
import top.continew.starter.extension.crud.service.BaseServiceImpl;
import top.continew.admin.education.mapper.LessonMapper;
import top.continew.admin.education.mapper.SalaryMapper;
import top.continew.admin.education.mapper.TeacherMapper;
import top.continew.admin.education.model.entity.SalaryDO;
import top.continew.admin.education.model.entity.TeacherDO;
import top.continew.admin.education.model.query.SalaryQuery;
import top.continew.admin.education.model.req.SalaryBatchImportReq;
import top.continew.admin.education.model.req.SalaryBatchSettleReq;
import top.continew.admin.education.model.req.SalaryReq;
import top.continew.admin.education.model.resp.SalaryBatchImportResp;
import top.continew.admin.education.model.resp.SalaryDetailResp;
import top.continew.admin.education.model.resp.SalaryPageResp;
import top.continew.admin.education.model.resp.SalaryResp;
import top.continew.admin.education.service.SalaryService;
import top.continew.admin.education.util.SalaryCalculationUtil;
import top.continew.starter.core.exception.BusinessException;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 薪资业务实现
 *
 * @author don
 * @since 2025/05/13 22:43
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SalaryServiceImpl extends BaseServiceImpl<SalaryMapper, SalaryDO, SalaryResp, SalaryDetailResp, SalaryQuery, SalaryReq> implements SalaryService {

    private final TeacherMapper teacherMapper;
    private final LessonMapper lessonMapper;

    @Override
    public SalaryPageResp pageWithSummary(SalaryQuery query, PageQuery pageQuery) {
        PageResp<SalaryResp> pageResp = super.page(query, pageQuery);

        QueryWrapper<SalaryDO> summaryWrapper = this.buildQueryWrapper(query);
        summaryWrapper
            .select("COALESCE(SUM(course_amount), 0) AS total_amount, COALESCE(SUM(course_count), 0) AS total_count");
        List<Map<String, Object>> maps = baseMapper.selectMaps(summaryWrapper);

        SalaryPageResp resp = new SalaryPageResp();
        resp.setList(pageResp.getList());
        resp.setTotal(pageResp.getTotal());
        if (!maps.isEmpty() && maps.get(0) != null) {
            Map<String, Object> summary = maps.get(0);
            Object totalAmount = summary.get("total_amount");
            Object totalCount = summary.get("total_count");
            resp.setTotalCourseAmount(totalAmount != null ? new BigDecimal(totalAmount.toString()) : BigDecimal.ZERO);
            resp.setTotalCourseCount(totalCount != null ? ((Number)totalCount).intValue() : 0);
        } else {
            resp.setTotalCourseAmount(BigDecimal.ZERO);
            resp.setTotalCourseCount(0);
        }
        return resp;
    }

    @Override
    protected void beforeCreate(SalaryReq req) {
        // 根据教师ID获取教师信息
        TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
        if (teacher == null) {
            throw new BusinessException("教师不存在");
        }

        // 获取教师的单价(rate)
        Integer rate = teacher.getRate();
        if (rate == null) {
            throw new BusinessException("教师单价未设置");
        }

        // 获取所属组和教师姓名
        String groupName = teacher.getGroupName();
        String teacherName = teacher.getName();

        // 计算课程总金额：单价 * 课程总数
        BigDecimal courseAmount = BigDecimal.valueOf(rate).multiply(BigDecimal.valueOf(req.getCourseCount()));

        // 设置扣款金额，如果为空则默认为0
        BigDecimal deductionAmount = req.getDeductionAmount();
        if (deductionAmount == null) {
            deductionAmount = BigDecimal.ZERO;
            req.setDeductionAmount(deductionAmount);
        }

        // 小费将在 afterCreate 中根据课程总金额自动计算
        // 这里不再设置默认值

        // 设置计算的值到请求对象中
        req.setCourseAmount(courseAmount);
        req.setGroupName(groupName);
        req.setTeacherName(teacherName);
        req.setRecvName(teacher.getRecvName()); // 复制教师的收款人姓名

        super.beforeCreate(req);
    }

    @Override
    protected void afterCreate(SalaryReq req, SalaryDO entity) {
        // 设置教师信息
        TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
        if (teacher != null) {
            // 设置教师单价
            if (teacher.getRate() != null) {
                entity.setRate(teacher.getRate());
            }

            // 确保groupName已设置
            if (entity.getGroupName() == null && teacher.getGroupName() != null) {
                entity.setGroupName(teacher.getGroupName());
            }
            entity.setTeacherName(teacher.getName());
            // 复制教师的收款人姓名
            entity.setRecvName(teacher.getRecvName());
        }

        // 获取当前实体的金额值，确保没有null值
        BigDecimal courseAmount = entity.getCourseAmount() != null ? entity.getCourseAmount() : BigDecimal.ZERO;

        BigDecimal deductionAmount = entity.getDeductionAmount() != null
            ? entity.getDeductionAmount()
            : BigDecimal.ZERO;

        // 自动计算小费金额
        BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(courseAmount, entity.getTeacherName(), entity
            .getGroupName());
        entity.setTipAmount(tipAmount);

        // 重新计算最终支付金额
        BigDecimal finalAmount = courseAmount.subtract(deductionAmount).add(tipAmount);
        entity.setFinalAmount(finalAmount);

        // 设置默认状态：生效且未结算
        entity.setStatus(1); // 生效
        entity.setIsSettled(0); // 未结算

        // 更新实体以保存最终支付金额
        baseMapper.updateById(entity);

        super.afterCreate(req, entity);
    }

    @Override
    protected void beforeUpdate(SalaryReq req, Long id) {
        // 获取教师信息
        TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
        if (teacher != null) {
            // 设置教师单价
            if (req.getCourseCount() != null && teacher.getRate() != null) {
                req.setRate(teacher.getRate());
                // 重新计算课程总金额
                BigDecimal courseAmount = BigDecimal.valueOf(teacher.getRate())
                    .multiply(BigDecimal.valueOf(req.getCourseCount()));
                req.setCourseAmount(courseAmount);
            }

            // 设置教师姓名和所属组
            req.setTeacherName(teacher.getName());
            if (req.getGroupName() == null) {
                req.setGroupName(teacher.getGroupName());
            }
            // 复制教师的收款人姓名
            req.setRecvName(teacher.getRecvName());
        }

        // 确保扣款金额不为空
        if (req.getDeductionAmount() == null) {
            req.setDeductionAmount(BigDecimal.ZERO);
        }

        // 小费将在 afterUpdate 中根据课程总金额自动重新计算

        super.beforeUpdate(req, id);
    }

    @Override
    protected void afterUpdate(SalaryReq req, SalaryDO entity) {
        // 如果教师信息发生变化，更新收款人姓名
        if (req.getTeacherId() != null) {
            TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
            if (teacher != null && teacher.getRecvName() != null) {
                entity.setRecvName(teacher.getRecvName());
            }
        }

        // 特殊规则：如果是 Yham 或 Mae，自动从 edu_lesson 统计并叠加薪资
        applyLessonBasedBonusForSingleTeacher(entity);

        // 重新计算最终支付金额
        BigDecimal courseAmount = entity.getCourseAmount() != null ? entity.getCourseAmount() : BigDecimal.ZERO;
        BigDecimal deductionAmount = entity.getDeductionAmount() != null
            ? entity.getDeductionAmount()
            : BigDecimal.ZERO;

        // 自动计算小费金额
        BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(courseAmount, entity.getTeacherName(), entity
            .getGroupName());
        entity.setTipAmount(tipAmount);

        BigDecimal finalAmount = courseAmount.subtract(deductionAmount).add(tipAmount);

        entity.setFinalAmount(finalAmount);
        baseMapper.updateById(entity);

        super.afterUpdate(req, entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalaryBatchImportResp batchImport(SalaryBatchImportReq req) {
        // 获取日期范围（默认为本周）
        LocalDate startDate = req.getStartDate();
        LocalDate endDate = req.getEndDate();
        if (startDate == null || endDate == null) {
            LocalDate today = LocalDate.now();
            startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            endDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        }

        log.info("开始批量导入薪资数据，日期范围：{} 至 {}", startDate, endDate);

        // 解析导入数据
        String[] lines = req.getImportData().split("\n");
        List<SalaryBatchImportResp.ImportFailureDetail> failures = new ArrayList<>();
        int successCount = 0;

        // 查询所有教师，构建名称到教师的映射
        List<TeacherDO> allTeachers = teacherMapper.selectList(null);
        Map<String, TeacherDO> teacherMap = allTeachers.stream()
            .collect(Collectors.toMap(TeacherDO::getName, t -> t, (t1, t2) -> t1));

        // 查询本周期所有薪资记录
        LocalDate finalStartDate = startDate;
        LocalDate finalEndDate = endDate;
        Map<Long, SalaryDO> existingSalaryMap = baseMapper.lambdaQuery()
            .ge(SalaryDO::getStartDate, startDate)
            .le(SalaryDO::getEndDate, endDate)
            .list()
            .stream()
            .collect(Collectors.toMap(SalaryDO::getTeacherId, s -> s, (s1, s2) -> s1));
        // 逐行处理
        for (String line : lines) {
            if (StrUtil.isBlank(line)) {
                continue;
            }

            try {
                // 解析每行数据（格式：教师名\t课程数量）
                String[] parts = line.trim().split("\t");
                if (parts.length < 2) {
                    failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                        .teacherName(line.trim())
                        .reason("数据格式错误，应为：教师名[Tab]课程数量")
                        .build());
                    continue;
                }

                String teacherName = parts[0].trim();
                Integer courseCount;
                try {
                    courseCount = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                        .teacherName(teacherName)
                        .reason("课程数量格式错误：" + parts[1])
                        .build());
                    continue;
                }

                // 查找教师
                TeacherDO teacher = teacherMap.get(teacherName);
                if (teacher == null) {
                    failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                        .teacherName(teacherName)
                        .courseCount(courseCount)
                        .reason("系统中未找到该教师")
                        .build());
                    continue;
                }

                // 检查教师单价
                if (teacher.getRate() == null) {
                    failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                        .teacherName(teacherName)
                        .courseCount(courseCount)
                        .reason("教师单价未设置")
                        .build());
                    continue;
                }

                // 查找或创建薪资记录
                SalaryDO salary = existingSalaryMap.get(teacher.getId());
                if (salary == null) {
                    // 创建新的薪资记录
                    salary = createNewSalary(teacher, finalStartDate, finalEndDate, courseCount);
                    baseMapper.insert(salary);
                    existingSalaryMap.put(teacher.getId(), salary);
                } else {
                    // 检查是否已结算
                    if (salary.getIsSettled() != null && salary.getIsSettled() == 1) {
                        failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                            .teacherName(teacherName)
                            .courseCount(courseCount)
                            .reason("该教师本周期薪资已结算，无法修改")
                            .build());
                        continue;
                    }
                    // 更新现有薪资记录
                    updateSalaryCourseCount(salary, teacher, courseCount);
                    baseMapper.updateById(salary);
                }

                successCount++;
                log.debug("成功导入教师[{}]的课程数据，课程数：{}", teacherName, courseCount);

            } catch (Exception e) {
                log.error("导入数据出错：{}", line, e);
                failures.add(SalaryBatchImportResp.ImportFailureDetail.builder()
                    .teacherName(line.substring(0, Math.min(line.length(), 50)))
                    .reason("处理异常：" + e.getMessage())
                    .build());
            }
        }

        log.info("批量导入完成，成功：{}，失败：{}", successCount, failures.size());

        // 特殊规则：Mae的组员课时奖励
        // Mae的group（groupName = "Mae"）成员的总课时数 × 5，追加到Mae的课时费中（不含Mae自己的课时数）
        applyMaeBonusRule(teacherMap, existingSalaryMap, finalStartDate, finalEndDate);

        // 特殊规则：Yham 和 Mae 的 edu_lesson 课时奖励
        // 从 edu_lesson 表统计实际课时数，按特定单价（Yham: 100, Mae: 120）计算额外薪资
        applyLessonBasedBonusRule(teacherMap, existingSalaryMap, finalStartDate, finalEndDate);

        return SalaryBatchImportResp.builder()
            .successCount(successCount)
            .failureCount(failures.size())
            .failures(failures)
            .build();
    }

    /**
     * 计算并应用 Mae 的组员课时奖励
     * 规则：groupName = "Mae" 的所有组员（不含 Mae 本人）的课时数总和 × 5，叠加到 Mae 的课时费
     */
    private void applyMaeBonusRule(Map<String, TeacherDO> teacherMap,
                                   Map<Long, SalaryDO> existingSalaryMap,
                                   LocalDate startDate,
                                   LocalDate endDate) {
        TeacherDO maeTeacher = teacherMap.get("Mae");
        if (maeTeacher == null) {
            return;
        }

        int groupMemberCourseTotal = existingSalaryMap.values()
            .stream()
            .filter(s -> "Mae".equalsIgnoreCase(s.getGroupName()) && !"Mae".equalsIgnoreCase(s.getTeacherName()))
            .mapToInt(s -> s.getCourseCount() != null ? s.getCourseCount() : 0)
            .sum();

        if (groupMemberCourseTotal <= 0) {
            return;
        }

        BigDecimal maeBonus = BigDecimal.valueOf((long)groupMemberCourseTotal * 5);
        log.info("Mae特殊规则：组员总课时数={}，奖励金额={}", groupMemberCourseTotal, maeBonus);

        SalaryDO maeSalary = existingSalaryMap.get(maeTeacher.getId());
        if (maeSalary == null) {
            maeSalary = createNewSalary(maeTeacher, startDate, endDate, 0);
            maeSalary.setCourseAmount(maeBonus);
            BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(maeBonus, "Mae", maeTeacher.getGroupName());
            maeSalary.setTipAmount(tipAmount);
            maeSalary.setFinalAmount(maeBonus.add(tipAmount));
            baseMapper.insert(maeSalary);
        } else {
            BigDecimal newCourseAmount = (maeSalary.getCourseAmount() != null
                ? maeSalary.getCourseAmount()
                : BigDecimal.ZERO).add(maeBonus);
            maeSalary.setCourseAmount(newCourseAmount);
            BigDecimal deductionAmount = maeSalary.getDeductionAmount() != null
                ? maeSalary.getDeductionAmount()
                : BigDecimal.ZERO;
            BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(newCourseAmount, "Mae", maeSalary
                .getGroupName());
            maeSalary.setTipAmount(tipAmount);
            maeSalary.setFinalAmount(newCourseAmount.subtract(deductionAmount).add(tipAmount));
            baseMapper.updateById(maeSalary);
        }
    }

    /**
     * 计算并应用基于 edu_lesson 的额外薪资
     * 规则：统计 Yham 和 Mae 在 edu_lesson 表中的实际课时数，按特定单价计算额外薪资
     * - Yham: 每节课 100
     * - Mae: 每节课 120
     */
    private void applyLessonBasedBonusRule(Map<String, TeacherDO> teacherMap,
                                           Map<Long, SalaryDO> existingSalaryMap,
                                           LocalDate startDate,
                                           LocalDate endDate) {
        // 定义需要统计的教师及其单价
        Map<String, Integer> teacherRates = Map.of(
            "Yham", 100,
            "Mae", 120
        );

        try {
            // 从 edu_lesson 表统计 Yham 和 Mae 的课时数
            List<String> teacherNames = new ArrayList<>(teacherRates.keySet());
            List<Map<String, Object>> lessonStats = lessonMapper.countLessonsByTeachers(teacherNames, startDate, endDate);

            if (lessonStats.isEmpty()) {
                log.info("edu_lesson 特殊规则：未找到 Yham 和 Mae 的课时数据");
                return;
            }

            log.info("edu_lesson 特殊规则：开始处理 {} 位教师的课时数据", lessonStats.size());

            // 处理每位教师的课时统计
            for (Map<String, Object> stat : lessonStats) {
                String teacherName = (String) stat.get("teacher_name");
                Object teacherIdObj = stat.get("teacher_id");
                Object courseCountObj = stat.get("course_count");

                if (teacherName == null || teacherIdObj == null || courseCountObj == null) {
                    log.warn("edu_lesson 统计数据不完整，跳过：{}", stat);
                    continue;
                }

                // 获取教师ID和课程数量
                Long teacherId = ((Number) teacherIdObj).longValue();
                Integer lessonCount = ((Number) courseCountObj).intValue();

                // 获取该教师的单价
                Integer rate = teacherRates.get(teacherName);
                if (rate == null) {
                    log.warn("教师 {} 未配置单价，跳过", teacherName);
                    continue;
                }

                // 计算额外薪资
                BigDecimal lessonBonus = BigDecimal.valueOf((long) lessonCount * rate);
                log.info("edu_lesson 特殊规则：教师[{}]课时数={}，单价={}，额外薪资={}",
                    teacherName, lessonCount, rate, lessonBonus);

                // 查找或创建教师的薪资记录
                TeacherDO teacher = teacherMap.get(teacherName);
                if (teacher == null) {
                    log.warn("系统中未找到教师 {}，尝试通过ID查询", teacherName);
                    teacher = teacherMapper.selectById(teacherId);
                    if (teacher == null) {
                        log.error("无法找到教师 {} (ID: {})，跳过", teacherName, teacherId);
                        continue;
                    }
                }

                SalaryDO salary = existingSalaryMap.get(teacher.getId());
                if (salary == null) {
                    // 创建新的薪资记录
                    salary = createNewSalary(teacher, startDate, endDate, 0);
                    salary.setCourseAmount(lessonBonus);
                    BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(lessonBonus, teacherName, teacher.getGroupName());
                    salary.setTipAmount(tipAmount);
                    salary.setFinalAmount(lessonBonus.add(tipAmount));
                    baseMapper.insert(salary);
                    existingSalaryMap.put(teacher.getId(), salary);
                    log.info("为教师 {} 创建新薪资记录，edu_lesson 额外薪资={}", teacherName, lessonBonus);
                } else {
                    // 叠加到现有薪资记录
                    BigDecimal originalAmount = salary.getCourseAmount() != null
                        ? salary.getCourseAmount()
                        : BigDecimal.ZERO;
                    BigDecimal newCourseAmount = originalAmount.add(lessonBonus);
                    salary.setCourseAmount(newCourseAmount);

                    BigDecimal deductionAmount = salary.getDeductionAmount() != null
                        ? salary.getDeductionAmount()
                        : BigDecimal.ZERO;

                    // 重新计算小费（基于新的课程总金额）
                    BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(newCourseAmount, teacherName, salary.getGroupName());
                    salary.setTipAmount(tipAmount);

                    // 重新计算最终金额
                    salary.setFinalAmount(newCourseAmount.subtract(deductionAmount).add(tipAmount));
                    baseMapper.updateById(salary);
                    log.info("更新教师 {} 薪资记录，原金额={}，edu_lesson 额外薪资={}，新总金额={}",
                        teacherName, originalAmount, lessonBonus, newCourseAmount);
                }
            }

            log.info("edu_lesson 特殊规则处理完成");

        } catch (Exception e) {
            log.error("应用 edu_lesson 特殊规则时发生错误", e);
            // 不抛出异常，避免影响整个批量导入流程
        }
    }

    /**
     * 为单个教师应用基于 edu_lesson 的额外薪资（用于单条修改）
     * 规则：如果是 Yham 或 Mae，从 edu_lesson 表统计实际课时数并计算额外薪资
     * - Yham: 每节课 100
     * - Mae: 每节课 120
     *
     * @param salary 薪资记录（会被修改）
     */
    private void applyLessonBasedBonusForSingleTeacher(SalaryDO salary) {
        if (salary == null || salary.getTeacherName() == null) {
            return;
        }

        String teacherName = salary.getTeacherName();

        // 只处理 Yham 和 Mae
        if (!"Yham".equalsIgnoreCase(teacherName) && !"Mae".equalsIgnoreCase(teacherName)) {
            return;
        }

        // 检查日期范围
        if (salary.getStartDate() == null || salary.getEndDate() == null) {
            log.warn("教师 {} 的薪资记录缺少日期范围，跳过 edu_lesson 计算", teacherName);
            return;
        }

        try {
            // 定义单价
            int lessonRate = "Yham".equalsIgnoreCase(teacherName) ? 100 : 120;

            // 从 edu_lesson 表统计课时数
            List<Map<String, Object>> lessonStats = lessonMapper.countLessonsByTeachers(
                Arrays.asList(teacherName),
                salary.getStartDate(),
                salary.getEndDate()
            );

            if (lessonStats.isEmpty()) {
                log.info("教师 {} 在 {} 至 {} 期间没有 edu_lesson 数据",
                    teacherName, salary.getStartDate(), salary.getEndDate());
                return;
            }

            // 获取课时数
            Map<String, Object> stat = lessonStats.get(0);
            Object courseCountObj = stat.get("course_count");
            if (courseCountObj == null) {
                return;
            }

            Integer lessonCount = ((Number) courseCountObj).intValue();
            if (lessonCount <= 0) {
                return;
            }

            // 计算额外薪资
            BigDecimal lessonBonus = BigDecimal.valueOf((long) lessonCount * lessonRate);
            log.info("单条修改 - 教师[{}]课时数={}，单价={}，edu_lesson 额外薪资={}",
                teacherName, lessonCount, lessonRate, lessonBonus);

            // 先计算基础薪资（根据课程总数和教师单价）
            BigDecimal baseSalary = BigDecimal.ZERO;
            if (salary.getCourseCount() != null && salary.getCourseCount() > 0 && salary.getRate() != null) {
                baseSalary = BigDecimal.valueOf(salary.getRate()).multiply(BigDecimal.valueOf(salary.getCourseCount()));
            }

            // 最终薪资 = 基础薪资 + edu_lesson 额外薪资
            BigDecimal totalCourseAmount = baseSalary.add(lessonBonus);
            salary.setCourseAmount(totalCourseAmount);

            log.info("单条修改 - 教师[{}]基础薪资={}，edu_lesson 额外={}，总薪资={}",
                teacherName, baseSalary, lessonBonus, totalCourseAmount);

        } catch (Exception e) {
            log.error("为教师 {} 应用 edu_lesson 薪资时发生错误", teacherName, e);
            // 不抛出异常，避免影响修改流程
        }
    }

    /**
     * 创建新的薪资记录
     */
    private SalaryDO createNewSalary(TeacherDO teacher, LocalDate startDate, LocalDate endDate, Integer courseCount) {
        SalaryDO salary = new SalaryDO();
        salary.setTeacherId(teacher.getId());
        salary.setTeacherName(teacher.getName());
        salary.setStartDate(startDate);
        salary.setEndDate(endDate);
        salary.setCourseCount(courseCount);
        salary.setRate(teacher.getRate());
        salary.setGroupName(teacher.getGroupName());

        // 计算金额
        BigDecimal courseAmount = BigDecimal.valueOf(teacher.getRate()).multiply(BigDecimal.valueOf(courseCount));
        salary.setCourseAmount(courseAmount);
        salary.setDeductionAmount(BigDecimal.ZERO);

        // 自动计算小费金额
        BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(courseAmount, teacher.getName(), teacher
            .getGroupName());
        salary.setTipAmount(tipAmount);

        // 计算最终金额
        BigDecimal finalAmount = courseAmount.add(tipAmount);
        salary.setFinalAmount(finalAmount);

        salary.setStatus(1); // 生效
        salary.setIsSettled(0); // 未结算
        salary.setRecvName(teacher.getRecvName()); // 复制教师的收款人姓名

        return salary;
    }

    /**
     * 更新薪资记录的课程数量
     */
    private void updateSalaryCourseCount(SalaryDO salary, TeacherDO teacher, Integer courseCount) {
        salary.setCourseCount(courseCount);

        // 重新计算金额
        BigDecimal courseAmount = BigDecimal.valueOf(teacher.getRate()).multiply(BigDecimal.valueOf(courseCount));
        salary.setCourseAmount(courseAmount);

        BigDecimal deductionAmount = salary.getDeductionAmount() != null
            ? salary.getDeductionAmount()
            : BigDecimal.ZERO;

        // 自动重新计算小费金额
        BigDecimal tipAmount = SalaryCalculationUtil.calculateTipAmount(courseAmount, teacher.getName(), teacher
            .getGroupName());
        salary.setTipAmount(tipAmount);

        BigDecimal finalAmount = courseAmount.subtract(deductionAmount).add(tipAmount);
        salary.setFinalAmount(finalAmount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchSettle(SalaryBatchSettleReq req) {
        if (req.getIds() == null || req.getIds().isEmpty()) {
            throw new BusinessException("薪资记录ID列表不能为空");
        }

        log.info("开始批量结算薪资，记录数量: {}", req.getIds().size());

        // 查询待结算的薪资记录
        List<SalaryDO> salaries = baseMapper.selectBatchIds(req.getIds());
        if (salaries.isEmpty()) {
            throw new BusinessException("未找到待结算的薪资记录");
        }

        // 检查是否有已结算的记录
        List<SalaryDO> settledSalaries = salaries.stream()
            .filter(salary -> salary.getIsSettled() != null && salary.getIsSettled() == 1)
            .collect(Collectors.toList());

        if (!settledSalaries.isEmpty()) {
            String settledNames = settledSalaries.stream()
                .map(SalaryDO::getTeacherName)
                .collect(Collectors.joining(", "));
            throw new BusinessException("以下薪资记录已结算，无法重复结算: " + settledNames);
        }

        // 检查是否有失效的记录
        List<SalaryDO> inactiveSalaries = salaries.stream()
            .filter(salary -> salary.getStatus() == null || salary.getStatus() != 1)
            .collect(Collectors.toList());

        if (!inactiveSalaries.isEmpty()) {
            String inactiveNames = inactiveSalaries.stream()
                .map(SalaryDO::getTeacherName)
                .collect(Collectors.joining(", "));
            throw new BusinessException("以下薪资记录状态异常，无法结算: " + inactiveNames);
        }

        // 批量更新结算状态
        int successCount = 0;
        for (SalaryDO salary : salaries) {
            boolean updated = baseMapper.lambdaUpdate()
                .eq(SalaryDO::getId, salary.getId())
                .eq(SalaryDO::getIsSettled, 0) // 确保只更新未结算的记录
                .set(SalaryDO::getIsSettled, 1)
                .update();

            if (updated) {
                successCount++;
                log.info("薪资记录[ID={}, 教师={}]已结算", salary.getId(), salary.getTeacherName());
            } else {
                log.warn("薪资记录[ID={}, 教师={}]结算失败，可能已被其他操作修改", salary.getId(), salary.getTeacherName());
            }
        }

        log.info("批量结算完成，成功结算 {} 条记录", successCount);
        return successCount;
    }
}