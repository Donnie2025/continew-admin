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

package top.continew.admin.controller.mini;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import top.continew.admin.common.satoken.StpMiniUtil;
import top.continew.admin.education.mapper.TeacherAgentMapper;
import top.continew.admin.education.model.entity.TeacherAgentDO;
import top.continew.admin.education.model.req.BatchLessonReq;
import top.continew.admin.education.model.req.CourseReq;
import top.continew.admin.education.model.req.CourseStudentReq;
import top.continew.admin.education.model.req.CourseTeacherReq;
import top.continew.admin.education.model.req.LessonReq;
import top.continew.admin.education.model.resp.CourseResp;
import top.continew.admin.education.model.resp.CourseStudentResp;
import top.continew.admin.education.model.resp.CourseTeacherResp;
import top.continew.admin.education.model.resp.LessonResp;
import top.continew.admin.education.service.CourseService;
import top.continew.admin.education.service.CourseStudentService;
import top.continew.admin.education.service.CourseTeacherService;
import top.continew.admin.education.service.LessonService;
import top.continew.starter.core.exception.BadRequestException;

import java.util.List;

/**
 * 小程序班级管理 API
 *
 * @author don
 * @since 2025/11/16
 */
@Slf4j
@Tag(name = "小程序班级管理 API")
@Validated
@RestController
@RequestMapping("/api/mini/course")
@RequiredArgsConstructor
@SaIgnore
public class MiniCourseController {

    private final CourseService courseService;
    private final CourseTeacherService courseTeacherService;
    private final CourseStudentService courseStudentService;
    private final LessonService lessonService;
    private final TeacherAgentMapper teacherAgentMapper;

    /**
     * 获取当前用户 agent_code 下的教室列表（教室管理功能）
     *
     * @param name 教室名称（可选，用于搜索）
     * @return 教室列表
     */
    @Operation(summary = "获取教室列表", description = "获取当前登录用户agent_code下的所有教室，支持按教室名搜索")
    @GetMapping
    public List<CourseResp> listCoursesByAgentCode(@RequestParam(required = false) String name) {
        log.info("获取教室列表，搜索条件: name={}", name);

        // 获取当前登录用户ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("当前登录教师ID: {}", currentTeacherId);

        // 获取当前教师的 agent_code（获取第一个管理员身份的代理商关联）
        LambdaQueryWrapper<TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)  // 必须是管理员
            .eq(TeacherAgentDO::getStatus, 1)
            .last("LIMIT 1");

        TeacherAgentDO relation = teacherAgentMapper.selectOne(wrapper);

        if (relation == null) {
            log.warn("教师ID {} 没有管理员权限，返回空列表", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        String agentCode = relation.getAgentCode();
        log.info("当前教师的agent_code: {}", agentCode);

        // 调用 Service 查询该 agent_code 下的所有教室
        return courseService.listByAgentCode(agentCode, name);
    }

    /**
     * 创建教室（教室管理功能）
     *
     * @param req 教室创建请求参数
     * @return 教室ID
     */
    @Operation(summary = "创建教室", description = "创建教室并关联教师和学生（自动设置当前用户的agent_code）")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public Long createCourse(@Valid @RequestBody CourseReq req) {
        log.info("创建教室，请求参数: {}", req);

        // 获取当前登录用户ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("当前登录教师ID: {}", currentTeacherId);

        // 获取当前教师的 agent_code（获取第一个管理员身份的代理商关联）
        LambdaQueryWrapper<TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)  // 必须是管理员
            .eq(TeacherAgentDO::getStatus, 1)
            .last("LIMIT 1");

        TeacherAgentDO relation = teacherAgentMapper.selectOne(wrapper);

        if (relation == null) {
            log.warn("教师ID {} 没有管理员权限", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        String agentCode = relation.getAgentCode();
        log.info("当前教师的agent_code: {}", agentCode);

        // 自动设置 agentCode
        req.setAgentCode(agentCode);

        // 创建教室
        Long courseId = courseService.create(req);
        log.info("教室创建成功，教室ID: {}", courseId);

        // 保存教师关联关系
        if (req.getTeacherIds() != null && !req.getTeacherIds().isEmpty()) {
            CourseTeacherReq teacherReq = new CourseTeacherReq();
            teacherReq.setCourseId(courseId);
            teacherReq.setTeacherIds(req.getTeacherIds());
            courseTeacherService.addTeachersToCourse(teacherReq);
            log.info("教室 {} 关联教师成功，教师数量: {}", courseId, req.getTeacherIds().size());
        }

        // 保存学生关联关系
        if (req.getStudentIds() != null && !req.getStudentIds().isEmpty()) {
            CourseStudentReq studentReq = new CourseStudentReq();
            studentReq.setCourseId(courseId);
            studentReq.setStudentIds(req.getStudentIds());
            courseStudentService.addStudentsToCourse(studentReq);
            log.info("教室 {} 关联学生成功，学生数量: {}", courseId, req.getStudentIds().size());
        }

        return courseId;
    }

    /**
     * 更新教室（教室管理功能）
     *
     * @param id  教室ID
     * @param req 教室更新请求参数
     */
    @Operation(summary = "更新教室", description = "更新教室信息并更新教师和学生关联关系")
    @PutMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public void updateCourse(@PathVariable Long id, @Valid @RequestBody CourseReq req) {
        log.info("更新教室，教室ID: {}, 请求参数: {}", id, req);

        // 获取当前登录用户ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("当前登录教师ID: {}", currentTeacherId);

        // 获取当前教师的 agent_code（验证权限）
        LambdaQueryWrapper<TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)  // 必须是管理员
            .eq(TeacherAgentDO::getStatus, 1)
            .last("LIMIT 1");

        TeacherAgentDO relation = teacherAgentMapper.selectOne(wrapper);

        if (relation == null) {
            log.warn("教师ID {} 没有管理员权限", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        String agentCode = relation.getAgentCode();

        // 验证教室是否属于当前 agent_code（安全检查）
        CourseResp existingCourse = courseService.getById(id);
        if (!agentCode.equals(existingCourse.getAgentCode())) {
            log.warn("教师 {} 尝试更新不属于自己代理商的教室 {}", currentTeacherId, id);
            throw new BadRequestException("无权操作该教室");
        }

        // 更新教室基本信息
        courseService.update(req, id);
        log.info("教室基本信息更新成功，教室ID: {}", id);

        // 更新教师关联关系
        if (req.getTeacherIds() != null) {
            CourseTeacherReq teacherReq = new CourseTeacherReq();
            teacherReq.setCourseId(id);
            teacherReq.setTeacherIds(req.getTeacherIds());
            courseTeacherService.addTeachersToCourse(teacherReq);
            log.info("教室 {} 教师关联关系更新成功，教师数量: {}", id, req.getTeacherIds().size());
        }

        // 更新学生关联关系
        if (req.getStudentIds() != null) {
            CourseStudentReq studentReq = new CourseStudentReq();
            studentReq.setCourseId(id);
            studentReq.setStudentIds(req.getStudentIds());
            courseStudentService.addStudentsToCourse(studentReq);
            log.info("教室 {} 学生关联关系更新成功，学生数量: {}", id, req.getStudentIds().size());
        }
    }

    /**
     * 删除教室（教室管理功能）
     *
     * @param id 教室ID
     */
    @Operation(summary = "删除教室", description = "删除教室（软删除，验证agent_code权限）")
    @DeleteMapping("/{id}")
    public void deleteCourse(@PathVariable Long id) {
        log.info("删除教室，教室ID: {}", id);

        // 获取当前登录用户ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("当前登录教师ID: {}", currentTeacherId);

        // 获取当前教师的 agent_code（验证权限）
        LambdaQueryWrapper<TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)  // 必须是管理员
            .eq(TeacherAgentDO::getStatus, 1)
            .last("LIMIT 1");

        TeacherAgentDO relation = teacherAgentMapper.selectOne(wrapper);

        if (relation == null) {
            log.warn("教师ID {} 没有管理员权限", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        String agentCode = relation.getAgentCode();

        // 验证教室是否属于当前 agent_code（安全检查）
        CourseResp existingCourse = courseService.getById(id);
        if (!agentCode.equals(existingCourse.getAgentCode())) {
            log.warn("教师 {} 尝试删除不属于自己代理商的教室 {}", currentTeacherId, id);
            throw new BadRequestException("无权操作该教室");
        }

        // 执行软删除
        courseService.delete(java.util.Collections.singletonList(id));
        log.info("教室删除成功，教室ID: {}", id);
    }

    /**
     * 获取班主任的班级列表（支持按班级名搜索）
     *
     * @param teacherIdentifier 班主任ID或手机号
     * @param name              班级名称（可选，用于搜索）
     * @return 班级列表
     */
    @Operation(summary = "获取班主任的班级列表", description = "班主任查看自己负责的班级，支持按班级名搜索")
    @GetMapping("/list/{teacherIdentifier}")
    public List<CourseResp> listCoursesByTeacher(@PathVariable String teacherIdentifier,
                                                 @RequestParam(required = false) String name) {
        return courseService.listByMainTeacher(teacherIdentifier, name);
    }

    /**
     * 获取班级详情
     *
     * @param courseId 班级ID
     * @return 班级详情
     */
    @Operation(summary = "获取班级详情", description = "获取班级的详细信息")
    @GetMapping("/{courseId}")
    public CourseResp getCourseDetail(@PathVariable Long courseId) {
        return courseService.getById(courseId);
    }

    /**
     * 为班级关联老师
     *
     * @param req 班级老师关联请求参数
     */
    @Operation(summary = "为班级关联老师", description = "班主任为班级关联上课老师")
    @PostMapping("/teacher")
    public void addTeachersToCourse(@Valid @RequestBody CourseTeacherReq req) {
        courseTeacherService.addTeachersToCourse(req);
    }

    /**
     * 取消班级老师关联
     *
     * @param courseId  班级ID
     * @param teacherId 老师ID
     */
    @Operation(summary = "取消班级老师关联", description = "班主任取消班级的上课老师关联")
    @DeleteMapping("/teacher/{courseId}/{teacherId}")
    public void removeTeacherFromCourse(@PathVariable Long courseId, @PathVariable Long teacherId) {
        courseTeacherService.removeTeacherFromCourse(courseId, teacherId);
    }

    /**
     * 获取班级关联的老师列表
     *
     * @param courseId 班级ID
     * @return 老师列表
     */
    @Operation(summary = "获取班级关联的老师列表", description = "获取班级所有关联的上课老师")
    @GetMapping("/teacher/{courseId}")
    public List<CourseTeacherResp> listTeachersByCourseId(@PathVariable Long courseId) {
        return courseTeacherService.listTeachersByCourseId(courseId);
    }

    /**
     * 更新班级学生关联（替换模式）
     *
     * @param req 班级学生关联请求参数
     */
    @Operation(summary = "更新班级学生关联", description = "替换模式更新班级的学生列表，最小化ClassIn交互")
    @PostMapping("/student")
    public void updateStudentsToCourse(@Valid @RequestBody CourseStudentReq req) {
        courseStudentService.updateStudentsToCourse(req);
    }

    /**
     * 取消班级学生关联
     *
     * @param courseId  班级ID
     * @param studentId 学生ID
     */
    @Operation(summary = "取消班级学生关联", description = "班主任取消班级的上课学生关联")
    @DeleteMapping("/student/{courseId}/{studentId}")
    public void removeStudentFromCourse(@PathVariable Long courseId, @PathVariable Long studentId) {
        courseStudentService.removeStudentFromCourse(courseId, studentId);
    }

    /**
     * 获取班级关联的学生列表
     *
     * @param courseId 班级ID
     * @return 学生列表
     */
    @Operation(summary = "获取班级关联的学生列表", description = "获取班级所有关联的上课学生")
    @GetMapping("/student/{courseId}")
    public List<CourseStudentResp> listStudentsByCourseId(@PathVariable Long courseId) {
        return courseStudentService.listStudentsByCourseId(courseId);
    }

    /**
     * 新增课节
     *
     * @param req 课节请求参数
     * @return 课节ID
     */
    @Operation(summary = "新增课节", description = "班主任为班级新增课节")
    @PostMapping("/lesson")
    public Long addLesson(@Valid @RequestBody LessonReq req) {
        return lessonService.create(req);
    }

    /**
     * 批量新增课节
     *
     * @param req 批量课节请求参数
     */
    @Operation(summary = "批量新增课节", description = "班主任为班级批量新增课节")
    @PostMapping("/lesson/batch")
    public void addLessonsBatch(@Valid @RequestBody BatchLessonReq req) {
        lessonService.createBatch(req);
    }

    /**
     * 获取班级的课节列表
     *
     * @param courseId 班级ID
     * @return 课节列表
     */
    @Operation(summary = "获取班级的课节列表", description = "获取班级所有课节")
    @GetMapping("/lesson/{courseId}")
    public List<LessonResp> listLessonsByCourseId(@PathVariable Long courseId) {
        return lessonService.listByCourseId(courseId);
    }

    /**
     * 获取老师的授课班级列表 (Group Class功能)
     * 注意：此接口仅限老师用户访问，需要通过手机号+密码登录且userType为teacher
     *
     * @return 课程列表
     */
    @Operation(summary = "获取老师的授课班级列表", description = "Group Class功能：获取当前老师的授课班级列表（根据edu_course_teacher表匹配，status=1，is_show=1）。注意：仅限老师用户访问")
    @GetMapping("/group-classes")
    public List<CourseResp> getGroupClasses() {
        // 获取当前登录用户ID（可能是学生ID或老师ID）
        Long userId = StpUtil.getLoginIdAsLong();

        // 注意：这里的userId可能是student ID或teacher ID
        // 如果是学生登录（微信登录），userId是edu_student表的ID  
        // 如果是老师登录（手机号+密码，userType=teacher），userId是edu_teacher表的ID
        // 
        // 1. 先根据teacher_id从edu_course_teacher表查询老师授课的课程ID列表
        List<Long> courseIds = courseTeacherService.listCourseIdsByTeacherId(userId);

        // 2. 根据课程ID列表查询符合条件的课程（status=1, is_show=1）
        return courseService.listVisibleCoursesByIds(courseIds);
    }
}
