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
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.continew.admin.education.mapper.CourseMapper;
import top.continew.admin.education.mapper.CourseScheduleMapper;
import top.continew.admin.education.mapper.TeacherMapper;
import top.continew.admin.education.model.entity.CourseDO;
import top.continew.admin.education.model.entity.CourseScheduleDO;
import top.continew.admin.education.model.entity.TeacherDO;
import top.continew.admin.education.model.req.CourseScheduleReq;
import top.continew.admin.education.model.resp.CourseScheduleResp;
import top.continew.admin.education.service.CourseScheduleService;
import top.continew.starter.core.validation.CheckUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 课程固定时间 Service 实现
 *
 * @author don
 * @since 2026/11/10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseScheduleServiceImpl implements CourseScheduleService {

    private final CourseScheduleMapper courseScheduleMapper;
    private final CourseMapper courseMapper;
    private final TeacherMapper teacherMapper;

    @Override
    public List<CourseScheduleResp> listSchedulesByCourseId(Long courseId) {
        LambdaQueryWrapper<CourseScheduleDO> wrapper = Wrappers.lambdaQuery(CourseScheduleDO.class)
            .eq(CourseScheduleDO::getCourseId, courseId)
            .eq(CourseScheduleDO::getStatus, 1)
            .orderByAsc(CourseScheduleDO::getWeekDay)
            .orderByAsc(CourseScheduleDO::getStartTime)
            .orderByAsc(CourseScheduleDO::getSort);

        List<CourseScheduleDO> schedules = courseScheduleMapper.selectList(wrapper);
        return schedules.stream()
            .map(schedule -> BeanUtil.copyProperties(schedule, CourseScheduleResp.class))
            .collect(Collectors.toList());
    }

    @Override
    public CourseScheduleResp getById(Long id) {
        CourseScheduleDO schedule = courseScheduleMapper.selectById(id);
        CheckUtils.throwIfNull(schedule, "课程固定时间不存在");
        CheckUtils.throwIf(schedule.getStatus() == 0, "课程固定时间已删除");

        return BeanUtil.copyProperties(schedule, CourseScheduleResp.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CourseScheduleReq req) {
        CourseScheduleDO entity = BeanUtil.copyProperties(req, CourseScheduleDO.class);

        // 填充课程名称（冗余字段）
        CourseDO course = courseMapper.selectById(req.getCourseId());
        CheckUtils.throwIfNull(course, "课程不存在");
        entity.setCourseName(course.getName());

        // 填充教师姓名（冗余字段）
        TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
        CheckUtils.throwIfNull(teacher, "教师不存在");
        entity.setTeacherName(teacher.getName());

        // 设置默认值
        entity.setStatus(1);
        if (entity.getSort() == null) {
            entity.setSort(999);
        }
        if (entity.getEnableRecording() == null) {
            entity.setEnableRecording(0);
        }

        courseScheduleMapper.insert(entity);
        log.info("创建课程固定时间成功，ID: {}, 课程ID: {}, 星期{}, 时间: {}",
            entity.getId(), req.getCourseId(), req.getWeekDay(), req.getStartTime());

        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CourseScheduleReq req) {
        CourseScheduleDO oldSchedule = courseScheduleMapper.selectById(id);
        CheckUtils.throwIfNull(oldSchedule, "课程固定时间不存在");
        CheckUtils.throwIf(oldSchedule.getStatus() == 0, "课程固定时间已删除");

        CourseScheduleDO entity = BeanUtil.copyProperties(req, CourseScheduleDO.class);
        entity.setId(id);

        // 填充课程名称（冗余字段）
        CourseDO course = courseMapper.selectById(req.getCourseId());
        CheckUtils.throwIfNull(course, "课程不存在");
        entity.setCourseName(course.getName());

        // 填充教师姓名（冗余字段）
        TeacherDO teacher = teacherMapper.selectById(req.getTeacherId());
        CheckUtils.throwIfNull(teacher, "教师不存在");
        entity.setTeacherName(teacher.getName());

        courseScheduleMapper.updateById(entity);
        log.info("更新课程固定时间成功，ID: {}, 课程ID: {}, 星期{}, 时间: {}",
            id, req.getCourseId(), req.getWeekDay(), req.getStartTime());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CourseScheduleDO schedule = courseScheduleMapper.selectById(id);
        CheckUtils.throwIfNull(schedule, "课程固定时间不存在");

        // 软删除：设置 status = 0
        schedule.setStatus(0);
        courseScheduleMapper.updateById(schedule);

        log.info("删除课程固定时间成功，ID: {}, 课程ID: {}", id, schedule.getCourseId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        for (Long id : ids) {
            delete(id);
        }

        log.info("批量删除课程固定时间成功，共 {} 条", ids.size());
    }
}
