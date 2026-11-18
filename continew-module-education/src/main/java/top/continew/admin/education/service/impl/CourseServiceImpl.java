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

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.continew.admin.education.client.ClassinClient;
import top.continew.admin.education.constant.ClassinConstants;
import top.continew.admin.education.enums.RecordStatusEnum;
import top.continew.admin.education.helper.ClassinHelper;
import top.continew.admin.education.mapper.CourseMapper;
import top.continew.admin.education.mapper.CourseScheduleMapper;
import top.continew.admin.education.mapper.CourseTeacherMapper;
import top.continew.admin.education.mapper.InstitutionMapper;
import top.continew.admin.education.mapper.LessonMapper;
import top.continew.admin.education.mapper.TeacherMapper;
import top.continew.admin.education.model.entity.ClassinUserDO;
import top.continew.admin.education.model.entity.CourseDO;
import top.continew.admin.education.model.entity.CourseScheduleDO;
import top.continew.admin.education.model.entity.InstitutionDO;
import top.continew.admin.education.model.entity.LessonDO;
import top.continew.admin.education.model.entity.TeacherDO;
import top.continew.admin.education.model.query.CourseQuery;
import top.continew.admin.education.model.req.BatchScheduleReq;
import top.continew.admin.education.model.req.CourseReq;
import top.continew.admin.education.model.req.LessonReq;
import top.continew.admin.education.model.req.classin.ClassinCourseAddReq;
import top.continew.admin.education.model.resp.BatchScheduleResp;
import top.continew.admin.education.model.resp.CheckScheduleResp;
import top.continew.admin.education.model.resp.ConflictInfo;
import top.continew.admin.education.model.resp.CourseDetailResp;
import top.continew.admin.education.model.resp.CourseResp;
import top.continew.admin.education.model.resp.CourseScheduleResp;
import top.continew.admin.education.model.resp.LessonSummary;
import top.continew.admin.education.service.CourseService;
import top.continew.admin.education.service.CourseStudentService;
import top.continew.admin.education.service.CourseTeacherService;
import top.continew.admin.education.service.LessonService;
import top.continew.admin.education.service.TeacherService;
import top.continew.starter.core.exception.BusinessException;
import top.continew.starter.core.validation.CheckUtils;
import top.continew.starter.extension.crud.model.query.PageQuery;
import top.continew.starter.extension.crud.model.resp.PageResp;
import top.continew.starter.extension.crud.service.BaseServiceImpl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 班级业务实现
 *
 * @author don
 * @since 2025/06/21 23:25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl extends BaseServiceImpl<CourseMapper, CourseDO, CourseResp, CourseDetailResp, CourseQuery, CourseReq> implements CourseService {

    private final TeacherService teacherService;
    private final TeacherMapper teacherMapper;
    private final InstitutionMapper institutionMapper;
    private final CourseScheduleMapper courseScheduleMapper;
    private final CourseTeacherMapper courseTeacherMapper;
    private final ClassinClient classinClient;
    private final ClassinHelper classinHelper;
    private final CourseTeacherService courseTeacherService;
    private final CourseStudentService courseStudentService;
    private final LessonMapper lessonMapper;
    private final LessonService lessonService;

    @Override
    public Long create(CourseReq req) {
        CourseDO entity = BeanUtil.copyProperties(req, CourseDO.class);

        // 1. 处理班主任信息
        String mainTeacherUid = null;
        boolean skipClassinIntegration = false;
        if (req.getMainTeacherId() != null && req.getInstitutionId() != null) {
            // 1.1 查询教师信息
            TeacherDO teacher = teacherMapper.selectById(req.getMainTeacherId());
            if (teacher != null) {
                // 检查是否是Acadsoc教师，如果是则跳过ClassIn对接
                if ("Acadsoc".equalsIgnoreCase(teacher.getName())) {
                    log.info("教师是Acadsoc，跳过ClassIn对接: teacherId={}, teacherName={}", req.getMainTeacherId(), teacher.getName());
                    skipClassinIntegration = true;
                } else {
                    // 1.2 查询或自动注册教师的 ClassIn 账号（使用课程所属机构）
                    ClassinUserDO classinTeacher = classinHelper.registerTeacherIfAbsent(req
                        .getMainTeacherId(), teacher, req.getInstitutionId());
                    if (classinTeacher != null) {
                        mainTeacherUid = classinTeacher.getClassinUid();
                        entity.setMainTeacherUid(mainTeacherUid);
                    }
                }
            }
        }

        // 2. 设置课程唯一标识 (用于对接)
        String courseUnique = UUID.randomUUID().toString().replace("-", "");
        entity.setCourseUnique(courseUnique);

        // 3. 调用 ClassIn 接口创建课程（如果不是Acadsoc教师）
        if (!skipClassinIntegration) {
            ClassinCourseAddReq classinReq = new ClassinCourseAddReq();
            classinReq.setCourseName(req.getName());
            classinReq.setCourseUniqueIdentity(courseUnique);
            classinReq.setMainTeacherUid(mainTeacherUid); // 如果为 null，ClassIn 不会设置班主任
            classinReq.setClassroomSettingId(req.getCourseSettingId());
            Long courseUid = classinClient.addCourse(classinReq);
            entity.setCourseUid(courseUid);
        } else {
            log.info("跳过ClassIn课程创建，因为教师是Acadsoc");
        }

        // 4. 保存到本地数据库
        baseMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void update(CourseReq req, Long id) {
        // 1. 查询原有课程信息
        CourseDO oldCourse = baseMapper.selectById(id);
        CheckUtils.throwIfNull(oldCourse, "课程不存在");

        // 2. 更新课程信息
        CourseDO entity = BeanUtil.copyProperties(req, CourseDO.class);
        entity.setId(id);

        // 3. 处理班主任信息变更
        String mainTeacherUid = oldCourse.getMainTeacherUid();
        boolean skipClassinIntegration = false;
        Long institutionId = req.getInstitutionId() != null ? req.getInstitutionId() : oldCourse.getInstitutionId();
        if (req.getMainTeacherId() != null && institutionId != null) {
            // 3.1 查询教师信息
            TeacherDO teacher = teacherMapper.selectById(req.getMainTeacherId());
            if (teacher != null) {
                // 检查是否是Acadsoc教师，如果是则跳过ClassIn对接
                if ("Acadsoc".equalsIgnoreCase(teacher.getName())) {
                    log.info("教师是Acadsoc，跳过ClassIn对接: teacherId={}, teacherName={}", req.getMainTeacherId(), teacher.getName());
                    skipClassinIntegration = true;
                } else {
                    // 3.2 查询或自动注册教师的 ClassIn 账号（使用课程所属机构）
                    ClassinUserDO classinTeacher = classinHelper.registerTeacherIfAbsent(req
                        .getMainTeacherId(), teacher, institutionId);
                    if (classinTeacher != null) {
                        mainTeacherUid = classinTeacher.getClassinUid();
                        entity.setMainTeacherUid(mainTeacherUid);
                    }
                }
            }
        } else {
            // 如果没有传班主任ID，保持原值
            entity.setMainTeacherId(oldCourse.getMainTeacherId());
            entity.setMainTeacherUid(oldCourse.getMainTeacherUid());
        }

        // 4. 保留原有的ClassIn课程ID和唯一标识
        entity.setCourseUid(oldCourse.getCourseUid());
        entity.setCourseUnique(oldCourse.getCourseUnique());

        // 5. 调用 ClassIn 接口更新课程（如果不是Acadsoc教师）
        if (!skipClassinIntegration && oldCourse.getCourseUid() != null) {
            try {
                ClassinCourseAddReq classinReq = new ClassinCourseAddReq();
                classinReq.setCourseName(req.getName());
                classinReq.setMainTeacherUid(mainTeacherUid);

                // 只有当courseSettingId不为null时才设置，避免传入不属于机构的设置ID
                if (req.getCourseSettingId() != null) {
                    classinReq.setClassroomSettingId(req.getCourseSettingId());
                    log.info("设置教室设置ID: {}", req.getCourseSettingId());
                } else {
                    log.info("课程无教室设置ID，跳过设置");
                }

                classinClient.editCourse(classinReq, oldCourse.getCourseUid());
                log.info("同步课程信息到ClassIn成功，课程ID：{}", id);
            } catch (Exception e) {
                log.error("同步课程信息到ClassIn失败，课程ID：{}，错误信息：{}", id, e.getMessage(), e);
                // 继续更新本地数据库，不因ClassIn同步失败而中断
            }
        } else {
            if (skipClassinIntegration) {
                log.info("跳过ClassIn课程更新，因为教师是Acadsoc");
            } else {
                log.warn("课程未关联ClassIn，跳过同步，课程ID：{}", id);
            }
        }

        // 6. 更新本地数据库
        baseMapper.updateById(entity);
    }

    @Override
    public CourseDetailResp get(Long id) {
        // 获取班级基本信息
        CourseDetailResp detail = super.get(id);

        // 检查是否已删除
        CourseDO course = baseMapper.selectById(id);
        if (course != null && course.getStatus() != null && course.getStatus() == 0) {
            CheckUtils.throwIf(true, "班级已被删除");
        }

        return detail;
    }

    @Override
    protected QueryWrapper<CourseDO> buildQueryWrapper(CourseQuery query) {
        // 先保存 teacherName，避免父类处理时出错（edu_course 表中没有 teacher_name 字段）
        String teacherName = query.getTeacherName();
        query.setTeacherName(null);

        QueryWrapper<CourseDO> queryWrapper = super.buildQueryWrapper(query);

        // 恢复 teacherName
        query.setTeacherName(teacherName);

        // 默认只查询未删除的数据（status != 0）
        queryWrapper.ne("status", 0);

        // 按教师姓名查询（关联表查询）
        if (StrUtil.isNotBlank(teacherName)) {
            // 先从 edu_course_teacher 表查询匹配教师名的课程ID列表
            LambdaQueryWrapper<top.continew.admin.education.model.entity.CourseTeacherDO> teacherWrapper =
                Wrappers.lambdaQuery(top.continew.admin.education.model.entity.CourseTeacherDO.class)
                    .like(top.continew.admin.education.model.entity.CourseTeacherDO::getTeacherName, teacherName)
                    .eq(top.continew.admin.education.model.entity.CourseTeacherDO::getStatus, 1)
                    .select(top.continew.admin.education.model.entity.CourseTeacherDO::getCourseId);

            List<top.continew.admin.education.model.entity.CourseTeacherDO> courseTeachers =
                courseTeacherMapper.selectList(teacherWrapper);

            if (!courseTeachers.isEmpty()) {
                List<Long> courseIds = courseTeachers.stream()
                    .map(top.continew.admin.education.model.entity.CourseTeacherDO::getCourseId)
                    .distinct()
                    .collect(Collectors.toList());
                queryWrapper.in("id", courseIds);
            } else {
                // 如果没有匹配的教师，返回空结果
                queryWrapper.eq("id", -1);
            }
        }

        // 默认排序：先按 sort 升序，再按创建时间倒序
        queryWrapper.orderByAsc("sort").orderByDesc("create_time");
        return queryWrapper;
    }

    @Override
    public PageResp<CourseResp> page(CourseQuery query, PageQuery pageQuery) {
        // 1. 查询分页数据
        PageResp<CourseResp> page = super.page(query, pageQuery);

        // 2. 填充班主任姓名、机构名称和数量统计
        List<CourseResp> records = page.getList();
        if (!records.isEmpty()) {
            // 2.1 收集所有课程ID
            List<Long> courseIds = records.stream()
                .map(CourseResp::getId)
                .collect(java.util.stream.Collectors.toList());

            // 2.2 批量查询教师和学生数量及列表（优化：避免N+1查询问题）
            java.util.Map<Long, Integer> teacherCountMap = courseTeacherService.countTeachersByCourseIds(courseIds);
            java.util.Map<Long, Integer> studentCountMap = courseStudentService.countStudentsByCourseIds(courseIds);
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseTeacherResp>> teacherListMap = courseTeacherService
                .listTeachersByCourseIds(courseIds);
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseStudentResp>> studentListMap = courseStudentService
                .listStudentsByCourseIds(courseIds);

            // 2.2.1 批量查询固定时间列表
            java.util.Map<Long, java.util.List<CourseScheduleResp>> scheduleListMap = new java.util.HashMap<>();
            if (!courseIds.isEmpty()) {
                com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CourseScheduleDO> scheduleWrapper =
                    com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery(CourseScheduleDO.class)
                        .in(CourseScheduleDO::getCourseId, courseIds)
                        .eq(CourseScheduleDO::getStatus, 1)
                        .orderByAsc(CourseScheduleDO::getWeekDay)
                        .orderByAsc(CourseScheduleDO::getStartTime);
                List<CourseScheduleDO> schedules = courseScheduleMapper.selectList(scheduleWrapper);
                scheduleListMap = schedules.stream()
                    .collect(java.util.stream.Collectors.groupingBy(
                        CourseScheduleDO::getCourseId,
                        java.util.stream.Collectors.mapping(
                            schedule -> BeanUtil.copyProperties(schedule, CourseScheduleResp.class),
                            java.util.stream.Collectors.toList()
                        )
                    ));
            }

            // 2.3 收集所有班主任ID
            List<Long> mainTeacherIds = records.stream()
                .map(CourseResp::getMainTeacherId)
                .filter(id -> id != null)
                .distinct()
                .collect(java.util.stream.Collectors.toList());

            // 2.4 批量查询所有班主任信息（优化：1次查询代替N次）
            java.util.Map<Long, String> teacherNameMap = new java.util.HashMap<>();
            if (!mainTeacherIds.isEmpty()) {
                com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TeacherDO> wrapper = com.baomidou.mybatisplus.core.toolkit.Wrappers
                    .lambdaQuery(TeacherDO.class)
                    .in(TeacherDO::getId, mainTeacherIds);
                List<TeacherDO> teachers = teacherMapper.selectList(wrapper);
                teacherNameMap = teachers.stream()
                    .collect(java.util.stream.Collectors.toMap(TeacherDO::getId, TeacherDO::getName));
            }

            // 2.5 收集所有机构ID
            List<Long> institutionIds = records.stream()
                .map(CourseResp::getInstitutionId)
                .filter(id -> id != null)
                .distinct()
                .collect(java.util.stream.Collectors.toList());

            // 2.6 批量查询所有机构信息（优化：1次查询代替N次）
            java.util.Map<Long, String> institutionNameMap = new java.util.HashMap<>();
            if (!institutionIds.isEmpty()) {
                com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<InstitutionDO> wrapper = com.baomidou.mybatisplus.core.toolkit.Wrappers
                    .lambdaQuery(InstitutionDO.class)
                    .in(InstitutionDO::getId, institutionIds);
                List<InstitutionDO> institutions = institutionMapper.selectList(wrapper);
                institutionNameMap = institutions.stream()
                    .collect(java.util.stream.Collectors.toMap(InstitutionDO::getId, InstitutionDO::getName));
            }

            // 2.7 填充所有信息
            for (CourseResp record : records) {
                // 填充数量统计（使用批量查询结果）
                record.setTeacherCount(teacherCountMap.getOrDefault(record.getId(), 0));
                record.setStudentCount(studentCountMap.getOrDefault(record.getId(), 0));

                // 填充教师和学生列表
                record.setTeachers(teacherListMap.get(record.getId()));
                record.setStudents(studentListMap.get(record.getId()));

                // 填充固定时间列表
                record.setSchedules(scheduleListMap.get(record.getId()));

                // 填充班主任姓名
                if (record.getMainTeacherId() != null) {
                    record.setMainTeacherName(teacherNameMap.get(record.getMainTeacherId()));
                }

                // 填充机构名称
                if (record.getInstitutionId() != null) {
                    record.setInstitutionName(institutionNameMap.get(record.getInstitutionId()));
                }
            }
        }

        return page;
    }

    @Override
    public List<CourseResp> listByAgentCode(String agentCode, String name) {
        log.info("查询代理商教室列表，agentCode: {}, name: {}", agentCode, name);

        if (StrUtil.isBlank(agentCode)) {
            log.warn("agentCode为空，返回空列表");
            return new ArrayList<>();
        }

        // 构建查询条件
        LambdaQueryWrapper<CourseDO> wrapper = Wrappers.lambdaQuery(CourseDO.class)
            .eq(CourseDO::getAgentCode, agentCode)
            .ne(CourseDO::getStatus, 0) // 排除已删除的教室
            .eq(CourseDO::getStatus, 1); // 只查询启用状态的教室

        // 如果提供了教室名称，添加模糊查询条件
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(CourseDO::getName, name);
        }

        // 按排序字段升序、创建时间倒序排列
        wrapper.orderByAsc(CourseDO::getSort).orderByDesc(CourseDO::getCreateTime);

        // 查询数据
        List<CourseDO> courses = baseMapper.selectList(wrapper);

        // 转换为响应对象
        List<CourseResp> respList = courses.stream().map(course -> {
            CourseResp resp = BeanUtil.copyProperties(course, CourseResp.class);
            return resp;
        }).collect(Collectors.toList());

        // 批量填充相关信息
        if (!respList.isEmpty()) {
            // 收集所有课程ID
            List<Long> courseIds = respList.stream().map(CourseResp::getId).collect(Collectors.toList());

            // 批量统计教师和学生数量
            java.util.Map<Long, Integer> teacherCountMap = courseTeacherService.countTeachersByCourseIds(courseIds);
            java.util.Map<Long, Integer> studentCountMap = courseStudentService.countStudentsByCourseIds(courseIds);

            // 批量查询教师和学生列表
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseTeacherResp>> teacherListMap = courseTeacherService
                .listTeachersByCourseIds(courseIds);
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseStudentResp>> studentListMap = courseStudentService
                .listStudentsByCourseIds(courseIds);

            // 批量查询课程固定时间
            LambdaQueryWrapper<CourseScheduleDO> scheduleWrapper = Wrappers.lambdaQuery(CourseScheduleDO.class)
                .in(CourseScheduleDO::getCourseId, courseIds)
                .eq(CourseScheduleDO::getStatus, 1)
                .orderByAsc(CourseScheduleDO::getWeekDay)
                .orderByAsc(CourseScheduleDO::getStartTime)
                .orderByAsc(CourseScheduleDO::getSort);
            List<CourseScheduleDO> allSchedules = courseScheduleMapper.selectList(scheduleWrapper);

            // 按课程ID分组
            java.util.Map<Long, java.util.List<CourseScheduleResp>> scheduleListMap = allSchedules.stream()
                .map(schedule -> BeanUtil.copyProperties(schedule, CourseScheduleResp.class))
                .collect(Collectors.groupingBy(CourseScheduleResp::getCourseId));

            // 收集所有班主任ID和机构ID
            List<Long> teacherIds = respList.stream()
                .map(CourseResp::getMainTeacherId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

            List<Long> institutionIds = respList.stream()
                .map(CourseResp::getInstitutionId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

            // 批量查询教师和机构信息
            java.util.Map<Long, String> teacherNameMap = new java.util.HashMap<>();
            if (!teacherIds.isEmpty()) {
                LambdaQueryWrapper<TeacherDO> teacherWrapper = Wrappers.lambdaQuery(TeacherDO.class)
                    .in(TeacherDO::getId, teacherIds);
                List<TeacherDO> teachers = teacherMapper.selectList(teacherWrapper);
                teacherNameMap = teachers.stream().collect(Collectors.toMap(TeacherDO::getId, TeacherDO::getName));
            }

            java.util.Map<Long, String> institutionNameMap = new java.util.HashMap<>();
            if (!institutionIds.isEmpty()) {
                LambdaQueryWrapper<InstitutionDO> institutionWrapper = Wrappers.lambdaQuery(InstitutionDO.class)
                    .in(InstitutionDO::getId, institutionIds);
                List<InstitutionDO> institutions = institutionMapper.selectList(institutionWrapper);
                institutionNameMap = institutions.stream()
                    .collect(Collectors.toMap(InstitutionDO::getId, InstitutionDO::getName));
            }

            // 填充所有信息
            for (CourseResp resp : respList) {
                // 填充数量统计
                resp.setTeacherCount(teacherCountMap.getOrDefault(resp.getId(), 0));
                resp.setStudentCount(studentCountMap.getOrDefault(resp.getId(), 0));

                // 填充教师和学生列表
                resp.setTeachers(teacherListMap.get(resp.getId()));
                resp.setStudents(studentListMap.get(resp.getId()));

                // 填充固定时间列表
                resp.setSchedules(scheduleListMap.get(resp.getId()));

                // 填充班主任姓名
                if (resp.getMainTeacherId() != null) {
                    resp.setMainTeacherName(teacherNameMap.get(resp.getMainTeacherId()));
                }

                // 填充机构名称
                if (resp.getInstitutionId() != null) {
                    resp.setInstitutionName(institutionNameMap.get(resp.getInstitutionId()));
                }
            }
        }

        log.info("查询到 {} 条教室记录", respList.size());
        return respList;
    }

    @Override
    public List<CourseResp> listByMainTeacher(String teacherIdentifier, String name) {
        log.info("查询班主任班级列表，teacherIdentifier: {}, name: {}", teacherIdentifier, name);

        if (StrUtil.isBlank(teacherIdentifier)) {
            log.warn("teacherIdentifier为空，返回空列表");
            return new ArrayList<>();
        }

        Long mainTeacherId;
        try {
            // 直接解析为Long类型的用户ID
            mainTeacherId = Long.parseLong(teacherIdentifier);
            log.info("解析teacherIdentifier为用户ID: {}", mainTeacherId);
        } catch (NumberFormatException e) {
            log.error("teacherIdentifier格式错误，无法解析为数字ID: {}", teacherIdentifier);
            return new ArrayList<>();
        }

        // 构建查询条件
        LambdaQueryWrapper<CourseDO> wrapper = Wrappers.lambdaQuery(CourseDO.class)
            .eq(CourseDO::getMainTeacherId, mainTeacherId)
            .ne(CourseDO::getStatus, 0) // 排除已删除的班级
            .eq(CourseDO::getStatus, 1); // 只查询启用状态的班级

        // 如果提供了班级名称，添加模糊查询条件
        if (StrUtil.isNotBlank(name)) {
            wrapper.like(CourseDO::getName, name);
        }

        // 按创建时间倒序排列
        wrapper.orderByDesc(CourseDO::getCreateTime);

        // 查询数据
        List<CourseDO> courses = baseMapper.selectList(wrapper);

        // 转换为响应对象
        List<CourseResp> respList = courses.stream().map(course -> {
            CourseResp resp = BeanUtil.copyProperties(course, CourseResp.class);
            return resp;
        }).collect(Collectors.toList());

        // 批量填充相关信息
        if (!respList.isEmpty()) {
            // 收集所有课程ID
            List<Long> courseIds = respList.stream().map(CourseResp::getId).collect(Collectors.toList());

            // 批量统计教师和学生数量
            java.util.Map<Long, Integer> teacherCountMap = courseTeacherService.countTeachersByCourseIds(courseIds);
            java.util.Map<Long, Integer> studentCountMap = courseStudentService.countStudentsByCourseIds(courseIds);

            // 批量查询教师和学生列表
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseTeacherResp>> teacherListMap = courseTeacherService
                .listTeachersByCourseIds(courseIds);
            java.util.Map<Long, java.util.List<top.continew.admin.education.model.resp.CourseStudentResp>> studentListMap = courseStudentService
                .listStudentsByCourseIds(courseIds);

            // 批量查询课程固定时间
            LambdaQueryWrapper<CourseScheduleDO> scheduleWrapper = Wrappers.lambdaQuery(CourseScheduleDO.class)
                .in(CourseScheduleDO::getCourseId, courseIds)
                .eq(CourseScheduleDO::getStatus, 1)
                .orderByAsc(CourseScheduleDO::getWeekDay)
                .orderByAsc(CourseScheduleDO::getStartTime)
                .orderByAsc(CourseScheduleDO::getSort);
            List<CourseScheduleDO> allSchedules = courseScheduleMapper.selectList(scheduleWrapper);

            // 按课程ID分组
            java.util.Map<Long, java.util.List<CourseScheduleResp>> scheduleListMap = allSchedules.stream()
                .map(schedule -> BeanUtil.copyProperties(schedule, CourseScheduleResp.class))
                .collect(Collectors.groupingBy(CourseScheduleResp::getCourseId));

            // 收集所有班主任ID和机构ID
            List<Long> teacherIds = respList.stream()
                .map(CourseResp::getMainTeacherId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

            List<Long> institutionIds = respList.stream()
                .map(CourseResp::getInstitutionId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

            // 批量查询教师和机构信息
            java.util.Map<Long, String> teacherNameMap = new java.util.HashMap<>();
            if (!teacherIds.isEmpty()) {
                LambdaQueryWrapper<TeacherDO> teacherWrapper = Wrappers.lambdaQuery(TeacherDO.class)
                    .in(TeacherDO::getId, teacherIds);
                List<TeacherDO> teachers = teacherMapper.selectList(teacherWrapper);
                teacherNameMap = teachers.stream().collect(Collectors.toMap(TeacherDO::getId, TeacherDO::getName));
            }

            java.util.Map<Long, String> institutionNameMap = new java.util.HashMap<>();
            if (!institutionIds.isEmpty()) {
                LambdaQueryWrapper<InstitutionDO> institutionWrapper = Wrappers.lambdaQuery(InstitutionDO.class)
                    .in(InstitutionDO::getId, institutionIds);
                List<InstitutionDO> institutions = institutionMapper.selectList(institutionWrapper);
                institutionNameMap = institutions.stream()
                    .collect(Collectors.toMap(InstitutionDO::getId, InstitutionDO::getName));
            }

            // 填充所有信息
            for (CourseResp resp : respList) {
                // 填充数量统计
                resp.setTeacherCount(teacherCountMap.getOrDefault(resp.getId(), 0));
                resp.setStudentCount(studentCountMap.getOrDefault(resp.getId(), 0));

                // 填充教师和学生列表
                resp.setTeachers(teacherListMap.get(resp.getId()));
                resp.setStudents(studentListMap.get(resp.getId()));

                // 填充固定时间列表
                resp.setSchedules(scheduleListMap.get(resp.getId()));

                // 填充班主任姓名
                if (resp.getMainTeacherId() != null) {
                    resp.setMainTeacherName(teacherNameMap.get(resp.getMainTeacherId()));
                }

                // 填充机构名称
                if (resp.getInstitutionId() != null) {
                    resp.setInstitutionName(institutionNameMap.get(resp.getInstitutionId()));
                }
            }
        }

        return respList;
    }

    @Override
    public CourseResp getById(Long id) {
        CourseDO course = baseMapper.selectById(id);
        CheckUtils.throwIfNull(course, "班级不存在");

        // 检查是否已删除
        if (course.getStatus() != null && course.getStatus() == 0) {
            CheckUtils.throwIf(true, "班级已被删除");
        }

        CourseResp resp = BeanUtil.copyProperties(course, CourseResp.class);

        // 统计教师和学生数量
        resp.setTeacherCount(courseTeacherService.countTeachersByCourseId(id));
        resp.setStudentCount(courseStudentService.countStudentsByCourseId(id));

        // 填充班主任姓名
        if (course.getMainTeacherId() != null) {
            TeacherDO teacher = teacherMapper.selectById(course.getMainTeacherId());
            if (teacher != null) {
                resp.setMainTeacherName(teacher.getName());
            }
        }

        // 填充机构名称
        if (course.getInstitutionId() != null) {
            InstitutionDO institution = institutionMapper.selectById(course.getInstitutionId());
            if (institution != null) {
                resp.setInstitutionName(institution.getName());
            }
        }

        return resp;
    }

    @Override
    public List<CourseResp> listVisibleCoursesByIds(List<Long> courseIds) {
        if (courseIds == null || courseIds.isEmpty()) {
            return new ArrayList<>();
        }

        // 查询符合条件的课程：status=1, is_show=1, 且在指定的课程列表中
        LambdaQueryWrapper<CourseDO> wrapper = Wrappers.lambdaQuery(CourseDO.class)
            .in(CourseDO::getId, courseIds)
            .ne(CourseDO::getStatus, 0)        // 排除已删除的课程
            .eq(CourseDO::getStatus, 1)        // 只查询启用状态的课程
            .eq(CourseDO::getIsShow, true)     // 只查询显示的课程
            .orderByDesc(CourseDO::getCreateTime); // 按创建时间倒序

        List<CourseDO> courses = baseMapper.selectList(wrapper);
        if (courses.isEmpty()) {
            return new ArrayList<>();
        }

        // 转换为响应对象并填充相关信息
        List<CourseResp> respList = courses.stream()
            .map(course -> BeanUtil.copyProperties(course, CourseResp.class))
            .collect(Collectors.toList());

        // 批量填充相关信息（班主任姓名、机构名称、统计数据）
        List<Long> visibleCourseIds = respList.stream().map(CourseResp::getId).collect(Collectors.toList());

        // 批量统计教师和学生数量
        Map<Long, Integer> teacherCountMap = courseTeacherService.countTeachersByCourseIds(visibleCourseIds);
        Map<Long, Integer> studentCountMap = courseStudentService.countStudentsByCourseIds(visibleCourseIds);

        // 收集所有班主任ID和机构ID
        List<Long> teacherIds = respList.stream()
            .map(CourseResp::getMainTeacherId)
            .filter(id -> id != null)
            .distinct()
            .collect(Collectors.toList());

        List<Long> institutionIds = respList.stream()
            .map(CourseResp::getInstitutionId)
            .filter(id -> id != null)
            .distinct()
            .collect(Collectors.toList());

        // 批量查询教师和机构信息
        Map<Long, String> teacherNameMap = new HashMap<>();
        if (!teacherIds.isEmpty()) {
            LambdaQueryWrapper<TeacherDO> teacherWrapper = Wrappers.lambdaQuery(TeacherDO.class)
                .in(TeacherDO::getId, teacherIds);
            List<TeacherDO> teachers = teacherMapper.selectList(teacherWrapper);
            teacherNameMap = teachers.stream().collect(Collectors.toMap(TeacherDO::getId, TeacherDO::getName));
        }

        Map<Long, String> institutionNameMap = new HashMap<>();
        if (!institutionIds.isEmpty()) {
            LambdaQueryWrapper<InstitutionDO> institutionWrapper = Wrappers.lambdaQuery(InstitutionDO.class)
                .in(InstitutionDO::getId, institutionIds);
            List<InstitutionDO> institutions = institutionMapper.selectList(institutionWrapper);
            institutionNameMap = institutions.stream()
                .collect(Collectors.toMap(InstitutionDO::getId, InstitutionDO::getName));
        }

        // 填充所有信息
        for (CourseResp resp : respList) {
            // 填充数量统计
            resp.setTeacherCount(teacherCountMap.getOrDefault(resp.getId(), 0));
            resp.setStudentCount(studentCountMap.getOrDefault(resp.getId(), 0));

            // 填充班主任姓名
            if (resp.getMainTeacherId() != null) {
                resp.setMainTeacherName(teacherNameMap.get(resp.getMainTeacherId()));
            }

            // 填充机构名称
            if (resp.getInstitutionId() != null) {
                resp.setInstitutionName(institutionNameMap.get(resp.getInstitutionId()));
            }
        }

        return respList;
    }

    @Override
    public void delete(List<Long> ids) {
        log.info("开始软删除班级，班级IDs: {}", ids);

        // 执行删除前置处理
        this.beforeDelete(ids);

        // 软删除：将 status 设置为 0（已删除状态）
        for (Long id : ids) {
            CourseDO course = baseMapper.selectById(id);
            if (course != null) {
                course.setStatus(0);
                // updateById 会自动触发 MyBatis-Plus 的字段填充机制
                // update_time 和 update_user 会通过 @TableField(fill = FieldFill.UPDATE) 自动填充
                baseMapper.updateById(course);
                log.info("软删除班级成功，班级ID: {}, 班级名称: {}", id, course.getName());
            } else {
                log.warn("班级不存在，无法删除，班级ID: {}", id);
            }
        }

        // 执行删除后置处理
        this.afterDelete(ids);

        log.info("软删除班级完成，共处理 {} 条记录", ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchScheduleResp batchScheduleLessons(BatchScheduleReq req) {
        log.info("开始批量排课，请求参数：{}", req);

        // 1. 验证起始日期是否为周一
        if (req.getStartDate().getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new BusinessException("开始日期必须是周一");
        }

        // 2. 初始化响应对象
        BatchScheduleResp resp = new BatchScheduleResp();
        resp.setConflictLessons(new ArrayList<>());
        resp.setCreatedLessons(new ArrayList<>());

        int successCount = 0;
        int failCount = 0;
        int totalCount = 0;

        // 3. 遍历每个班级
        for (Long courseId : req.getCourseIds()) {
            // 3.1 查询班级信息
            CourseDO course = baseMapper.selectById(courseId);
            if (course == null) {
                log.warn("班级不存在，跳过，班级ID：{}", courseId);
                continue;
            }

            // 3.2 查询该班级的所有周课表模板（按时间排序）
            List<CourseScheduleDO> schedules = listActiveCourseSchedules(courseId);
            if (schedules.isEmpty()) {
                log.warn("班级没有配置周课表模板，跳过，班级ID：{}", courseId);
                continue;
            }

            // 3.3 获取该班级最后一个课节的序号，作为起始序号
            Integer lastSequence = getLastLessonSequence(courseId);
            int currentSequence = lastSequence + 1;
            log.info("班级[{}]开始排课，起始序号：{}", course.getName(), currentSequence);

            // 3.4 生成所有课程的时间点列表并排序
            List<ScheduledLesson> scheduledLessons = new ArrayList<>();
            for (int weekOffset = 0; weekOffset < req.getWeekCount(); weekOffset++) {
                for (CourseScheduleDO schedule : schedules) {
                    LocalDateTime lessonStartTime = calculateLessonDateTime(
                        req.getStartDate(), schedule, weekOffset
                    );
                    scheduledLessons.add(new ScheduledLesson(schedule, lessonStartTime));
                }
            }

            // 按时间排序，确保课节按时间顺序创建
            scheduledLessons.sort(Comparator.comparing(ScheduledLesson::getStartTime));

            // 3.5 遍历排序后的课程列表
            for (ScheduledLesson scheduledLesson : scheduledLessons) {
                totalCount++;
                CourseScheduleDO schedule = scheduledLesson.getSchedule();
                LocalDateTime lessonStartTime = scheduledLesson.getStartTime();

                // 跳过已经过期的时间（课程开始时间早于当前时间）
                if (lessonStartTime.isBefore(LocalDateTime.now())) {
                    log.info("跳过已过期的课程，班级：{}，时间：{}", course.getName(), lessonStartTime);
                    continue;
                }

                // 3.6 检测冲突（可选）
                if (Boolean.TRUE.equals(req.getCheckConflict())) {
                    ConflictInfo conflict = checkConflict(course, schedule, lessonStartTime);
                    if (conflict != null) {
                        resp.getConflictLessons().add(conflict);
                        failCount++;
                        // 冲突的课节不占用序号，保持当前序号不变
                        continue;
                    }
                }

                // 3.7 构建课程请求（使用当前序号）
                LessonReq lessonReq = buildLessonReq(course, schedule, lessonStartTime, currentSequence);

                // 3.8 创建课程
                try {
                    Long lessonId = lessonService.create(lessonReq);
                    successCount++;
                    currentSequence++; // 只有成功创建后才递增序号

                    // 记录成功创建的课程摘要
                    LessonSummary summary = new LessonSummary();
                    summary.setLessonId(lessonId);
                    summary.setCourseName(course.getName());
                    summary.setTeacherName(schedule.getTeacherName());
                    summary.setStartTime(lessonStartTime);
                    summary.setLessonName(lessonReq.getName());
                    resp.getCreatedLessons().add(summary);

                    log.info("课程创建成功，班级：{}，时间：{}，序号：{}",
                        course.getName(), lessonStartTime, currentSequence - 1);
                } catch (Exception e) {
                    failCount++;
                    // 创建失败的课节不占用序号，保持当前序号不变
                    log.error("课程创建失败，班级：{}，时间：{}，序号：{}，错误：{}",
                        course.getName(), lessonStartTime, currentSequence, e.getMessage(), e);

                    // 记录失败信息
                    ConflictInfo conflict = new ConflictInfo();
                    conflict.setCourseId(courseId);
                    conflict.setCourseName(course.getName());
                    conflict.setScheduleId(schedule.getId());
                    conflict.setConflictTime(lessonStartTime);
                    conflict.setConflictReason("创建失败：" + e.getMessage());
                    conflict.setTeacherName(schedule.getTeacherName());
                    resp.getConflictLessons().add(conflict);
                }
            }
        }

        // 4. 设置统计信息
        resp.setSuccessCount(successCount);
        resp.setFailCount(failCount);
        resp.setTotalSchedules(totalCount);

        log.info("批量排课完成，成功：{}，失败：{}，总计：{}", successCount, failCount, totalCount);
        return resp;
    }

    /**
     * 根据周课表和起始周一，计算实际上课时间
     *
     * @param startMonday 起始周一日期
     * @param schedule    周课表
     * @param weekOffset  周偏移量（0表示第一周）
     * @return 实际上课时间
     */
    private LocalDateTime calculateLessonDateTime(LocalDate startMonday,
                                                   CourseScheduleDO schedule,
                                                   int weekOffset) {
        // 1. 计算目标日期：起始周一 + (weekDay - 1)天 + weekOffset周
        LocalDate targetDate = startMonday
            .plusWeeks(weekOffset)
            .plusDays(schedule.getWeekDay() - 1);

        // 2. 组合日期和时间
        return LocalDateTime.of(targetDate, schedule.getStartTime());
    }

    /**
     * 从课节名称中提取序号
     * 例如："优言绘本共读(Elephant and Piggie) - 40" → 40
     *
     * @param lessonName 课节名称
     * @return 序号，如果无法提取则返回 null
     */
    private Integer extractSequenceFromLessonName(String lessonName) {
        if (lessonName == null || !lessonName.contains(" - ")) {
            return null;
        }

        try {
            String[] parts = lessonName.split(" - ");
            if (parts.length >= 2) {
                String sequencePart = parts[parts.length - 1].trim();
                return Integer.parseInt(sequencePart);
            }
        } catch (NumberFormatException e) {
            log.warn("无法从课节名称中提取序号：{}", lessonName);
        }

        return null;
    }

    /**
     * 获取该班级最后一个课节的序号
     * 从 edu_lesson 表中查询该班级最新的课节，提取序号
     *
     * @param courseId 班级ID
     * @return 最后一个课节的序号，如果没有找到则返回0
     */
    private Integer getLastLessonSequence(Long courseId) {
        LambdaQueryWrapper<LessonDO> wrapper = Wrappers.lambdaQuery(LessonDO.class)
            .eq(LessonDO::getCourseId, courseId)
            .ne(LessonDO::getStatus, RecordStatusEnum.DISABLED.getValue())
            .orderByDesc(LessonDO::getStartTime)
            .last("LIMIT 1");

        LessonDO lastLesson = lessonMapper.selectOne(wrapper);
        if (lastLesson != null && lastLesson.getName() != null) {
            Integer sequence = extractSequenceFromLessonName(lastLesson.getName());
            if (sequence != null) {
                log.info("班级[{}]最后一个课节序号：{}", courseId, sequence);
                return sequence;
            }
        }

        log.info("班级[{}]没有找到已有课节，从1开始", courseId);
        return 0;
    }

    /**
     * 查询班级的所有启用的周课表
     *
     * @param courseId 班级ID
     * @return 周课表列表
     */
    private List<CourseScheduleDO> listActiveCourseSchedules(Long courseId) {
        LambdaQueryWrapper<CourseScheduleDO> wrapper = Wrappers.lambdaQuery(CourseScheduleDO.class)
            .eq(CourseScheduleDO::getCourseId, courseId)
            .eq(CourseScheduleDO::getStatus, 1)
            .orderByAsc(CourseScheduleDO::getWeekDay)
            .orderByAsc(CourseScheduleDO::getStartTime)
            .orderByAsc(CourseScheduleDO::getSort);

        return courseScheduleMapper.selectList(wrapper);
    }

    /**
     * 检测该时间点是否已存在课程（重复排课）
     *
     * @param courseId  班级ID
     * @param teacherId 教师ID
     * @param startTime 开始时间
     * @return 是否重复
     */
    private boolean isDuplicateLesson(Long courseId, Long teacherId, LocalDateTime startTime) {
        LambdaQueryWrapper<LessonDO> wrapper = Wrappers.lambdaQuery(LessonDO.class)
            .eq(LessonDO::getCourseId, courseId)
            .eq(LessonDO::getTeacherId, teacherId)
            .eq(LessonDO::getStartTime, startTime)
            .ne(LessonDO::getStatus, RecordStatusEnum.DISABLED.getValue());

        return lessonMapper.selectCount(wrapper) > 0;
    }

    /**
     * 检测教师在该时间段是否有其他课程
     *
     * @param teacherId 教师ID
     * @param startTime 开始时间
     * @param duration  课程时长（分钟）
     * @return 是否冲突
     */
    private boolean isTeacherConflict(Long teacherId, LocalDateTime startTime, Long duration) {
        LocalDateTime endTime = startTime.plusMinutes(duration);

        QueryWrapper<LessonDO> wrapper = new QueryWrapper<>();
        wrapper.eq("teacher_id", teacherId)
            .ne("status", RecordStatusEnum.DISABLED.getValue())
            .and(w -> w
                // 新课程开始时间在已有课程期间
                .apply("start_time <= {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) > {0}", startTime)
                .or()
                // 新课程结束时间在已有课程期间
                .apply("start_time < {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) >= {0}", endTime)
                .or()
                // 新课程完全包含已有课程
                .apply("start_time >= {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) <= {1}",
                    startTime, endTime)
            );

        return lessonMapper.selectCount(wrapper) > 0;
    }

    /**
     * 检测班级在该时间段是否有其他课程
     *
     * @param courseId  班级ID
     * @param startTime 开始时间
     * @param duration  课程时长（分钟）
     * @return 是否冲突
     */
    private boolean isCourseConflict(Long courseId, LocalDateTime startTime, Long duration) {
        LocalDateTime endTime = startTime.plusMinutes(duration);

        QueryWrapper<LessonDO> wrapper = new QueryWrapper<>();
        wrapper.eq("course_id", courseId)
            .ne("status", RecordStatusEnum.DISABLED.getValue())
            .and(w -> w
                // 新课程开始时间在已有课程期间
                .apply("start_time <= {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) > {0}", startTime)
                .or()
                // 新课程结束时间在已有课程期间
                .apply("start_time < {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) >= {0}", endTime)
                .or()
                // 新课程完全包含已有课程
                .apply("start_time >= {0} AND DATE_ADD(start_time, INTERVAL duration MINUTE) <= {1}",
                    startTime, endTime)
            );

        return lessonMapper.selectCount(wrapper) > 0;
    }

    /**
     * 检测冲突
     *
     * @param course    班级信息
     * @param schedule  周课表
     * @param startTime 开始时间
     * @return 冲突信息，无冲突返回 null
     */
    private ConflictInfo checkConflict(CourseDO course, CourseScheduleDO schedule,
                                       LocalDateTime startTime) {
        Long duration = schedule.getDurationMinutes().longValue();

        // 1. 检测重复排课
        if (isDuplicateLesson(course.getId(), schedule.getTeacherId(), startTime)) {
            ConflictInfo conflict = new ConflictInfo();
            conflict.setCourseId(course.getId());
            conflict.setCourseName(course.getName());
            conflict.setScheduleId(schedule.getId());
            conflict.setConflictTime(startTime);
            conflict.setConflictReason("该时间段已存在相同课程");
            conflict.setTeacherName(schedule.getTeacherName());
            return conflict;
        }

        // 2. 检测教师时间冲突
        if (isTeacherConflict(schedule.getTeacherId(), startTime, duration)) {
            ConflictInfo conflict = new ConflictInfo();
            conflict.setCourseId(course.getId());
            conflict.setCourseName(course.getName());
            conflict.setScheduleId(schedule.getId());
            conflict.setConflictTime(startTime);
            conflict.setConflictReason("教师时间冲突：" + schedule.getTeacherName() + " 在该时间段有其他课程");
            conflict.setTeacherName(schedule.getTeacherName());
            return conflict;
        }

        // 3. 检测班级时间冲突
        if (isCourseConflict(course.getId(), startTime, duration)) {
            ConflictInfo conflict = new ConflictInfo();
            conflict.setCourseId(course.getId());
            conflict.setCourseName(course.getName());
            conflict.setScheduleId(schedule.getId());
            conflict.setConflictTime(startTime);
            conflict.setConflictReason("班级时间冲突：该时间段已有其他课程");
            conflict.setTeacherName(schedule.getTeacherName());
            return conflict;
        }

        return null;
    }

    /**
     * 构建课程请求对象
     *
     * @param course         班级信息
     * @param schedule       周课表
     * @param startTime      开始时间
     * @param lessonSequence 课节序号（全局递增）
     * @return 课程请求对象
     */
    private LessonReq buildLessonReq(CourseDO course, CourseScheduleDO schedule,
                                      LocalDateTime startTime, int lessonSequence) {
        LessonReq lessonReq = new LessonReq();
        lessonReq.setCourseId(course.getId());
        lessonReq.setCourseUid(course.getCourseUid());
        lessonReq.setTeacherId(schedule.getTeacherId());
        lessonReq.setStartTime(startTime);
        lessonReq.setDuration(schedule.getDurationMinutes().longValue());

        // 设置代理机构（与教室的代理机构保持一致）
        lessonReq.setAgentCode(course.getAgentCode());

        // 设置课程名称：班级名称 - 序号
        // 例如：优言绘本共读(Elephant and Piggie) - 40
        String lessonName = String.format("%s - %d", course.getName(), lessonSequence);
        lessonReq.setName(lessonName);

        // 设置录制状态
        lessonReq.setRecordState(schedule.getEnableRecording());

        // 设置上台人数
        if (schedule.getOnStage() != null) {
            lessonReq.setSeatNum(schedule.getOnStage());
        }

        // 设置默认值
        if (lessonReq.getLiveState() == null) {
            lessonReq.setLiveState(ClassinConstants.LIVE_STATE_DISABLED);
        }
        if (lessonReq.getOpenState() == null) {
            lessonReq.setOpenState(ClassinConstants.OPEN_STATE_PRIVATE);
        }

        return lessonReq;
    }

    @Override
    public CheckScheduleResp checkScheduleStatus(BatchScheduleReq req) {
        log.info("开始检查排课状态，请求参数：{}", req);

        // 1. 验证起始日期是否为周一
        if (req.getStartDate().getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new BusinessException("开始日期必须是周一");
        }

        // 2. 初始化响应对象
        CheckScheduleResp resp = new CheckScheduleResp();
        resp.setLessons(new ArrayList<>());

        int totalLessons = 0;
        int scheduledCount = 0;
        int unscheduledCount = 0;

        // 3. 遍历每个班级
        for (Long courseId : req.getCourseIds()) {
            // 3.1 查询班级信息
            CourseDO course = baseMapper.selectById(courseId);
            if (course == null) {
                log.warn("班级不存在，跳过，班级ID：{}", courseId);
                continue;
            }

            // 3.2 查询该班级的所有周课表模板（按时间排序）
            List<CourseScheduleDO> schedules = listActiveCourseSchedules(courseId);
            if (schedules.isEmpty()) {
                log.warn("班级没有配置周课表模板，跳过，班级ID：{}", courseId);
                continue;
            }

            // 3.3 获取该班级最后一个课节的序号，作为起始序号
            Integer lastSequence = getLastLessonSequence(courseId);
            int currentSequence = lastSequence + 1;

            // 3.4 生成所有课程的时间点列表并排序
            List<ScheduledLesson> scheduledLessons = new ArrayList<>();
            for (int weekOffset = 0; weekOffset < req.getWeekCount(); weekOffset++) {
                for (CourseScheduleDO schedule : schedules) {
                    LocalDateTime lessonStartTime = calculateLessonDateTime(
                        req.getStartDate(), schedule, weekOffset
                    );
                    scheduledLessons.add(new ScheduledLesson(schedule, lessonStartTime));
                }
            }

            // 按时间排序
            scheduledLessons.sort(Comparator.comparing(ScheduledLesson::getStartTime));

            // 3.5 遍历排序后的课程列表，检查每个时间槽的状态
            for (ScheduledLesson scheduledLesson : scheduledLessons) {
                CourseScheduleDO schedule = scheduledLesson.getSchedule();
                LocalDateTime lessonStartTime = scheduledLesson.getStartTime();

                // 跳过已经过期的时间（课程开始时间早于当前时间）
                if (lessonStartTime.isBefore(LocalDateTime.now())) {
                    log.debug("跳过已过期的课程，班级：{}，时间：{}", course.getName(), lessonStartTime);
                    continue;
                }

                totalLessons++;

                // 检查该时间槽是否已排课
                boolean isScheduled = isDuplicateLesson(courseId, schedule.getTeacherId(), lessonStartTime);

                // 构建检查项
                CheckScheduleResp.LessonCheckItem item = new CheckScheduleResp.LessonCheckItem();
                item.setCourseName(course.getName());
                item.setStartTime(lessonStartTime);
                item.setIsScheduled(isScheduled);
                item.setTeacherName(schedule.getTeacherName());

                if (isScheduled) {
                    scheduledCount++;
                    // 如果已排课，查询已存在的课节名称
                    LambdaQueryWrapper<LessonDO> wrapper = Wrappers.lambdaQuery(LessonDO.class)
                        .eq(LessonDO::getCourseId, courseId)
                        .eq(LessonDO::getTeacherId, schedule.getTeacherId())
                        .eq(LessonDO::getStartTime, lessonStartTime)
                        .ne(LessonDO::getStatus, RecordStatusEnum.DISABLED.getValue());
                    LessonDO existingLesson = lessonMapper.selectOne(wrapper);
                    if (existingLesson != null) {
                        item.setLessonName(existingLesson.getName());
                    }
                } else {
                    unscheduledCount++;
                    // 如果未排课，生成预期的课节名称
                    String lessonName = String.format("%s - %d", course.getName(), currentSequence);
                    item.setLessonName(lessonName);
                    currentSequence++;
                }

                resp.getLessons().add(item);
            }
        }

        // 4. 设置统计信息
        resp.setTotalLessons(totalLessons);
        resp.setScheduledCount(scheduledCount);
        resp.setUnscheduledCount(unscheduledCount);

        log.info("检查排课状态完成，总课节：{}，已排课：{}，未排课：{}",
            totalLessons, scheduledCount, unscheduledCount);
        return resp;
    }

    /**
     * 待排课程信息（用于排序）
     */
    @Data
    @AllArgsConstructor
    private static class ScheduledLesson {
        private CourseScheduleDO schedule;
        private LocalDateTime startTime;
    }
}