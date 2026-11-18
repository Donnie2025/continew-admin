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

package top.continew.admin.controller.education;

import top.continew.starter.extension.crud.enums.Api;

import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import top.continew.starter.extension.crud.annotation.CrudRequestMapping;
import top.continew.admin.common.controller.BaseController;
import top.continew.admin.education.model.query.CourseQuery;
import top.continew.admin.education.model.req.BatchScheduleReq;
import top.continew.admin.education.model.req.CourseReq;
import top.continew.admin.education.model.req.CourseTeacherReq;
import top.continew.admin.education.model.req.CourseStudentReq;
import top.continew.admin.education.model.req.CourseScheduleReq;
import top.continew.admin.education.model.resp.BatchScheduleResp;
import top.continew.admin.education.model.resp.CheckScheduleResp;
import top.continew.admin.education.model.resp.CourseDetailResp;
import top.continew.admin.education.model.resp.CourseResp;
import top.continew.admin.education.model.resp.CourseTeacherResp;
import top.continew.admin.education.model.resp.CourseStudentResp;
import top.continew.admin.education.model.resp.CourseScheduleResp;
import top.continew.admin.education.model.resp.LessonResp;
import top.continew.admin.education.service.CourseService;
import top.continew.admin.education.service.CourseTeacherService;
import top.continew.admin.education.service.CourseStudentService;
import top.continew.admin.education.service.CourseScheduleService;
import top.continew.admin.education.service.LessonService;

import java.util.List;

/**
 * 班级管理 API
 *
 * @author don
 * @since 2025/06/21 23:25
 */
@Tag(name = "班级管理 API")
@Validated
@RestController
@RequiredArgsConstructor
@CrudRequestMapping(value = "/education/course", api = {Api.PAGE, Api.GET, Api.CREATE, Api.UPDATE, Api.DELETE,
    Api.EXPORT})
public class CourseController extends BaseController<CourseService, CourseResp, CourseDetailResp, CourseQuery, CourseReq> {

    private final CourseTeacherService courseTeacherService;
    private final CourseStudentService courseStudentService;
    private final CourseScheduleService courseScheduleService;
    private final LessonService lessonService;

    /**
     * 为班级添加老师
     *
     * @param req 班级老师关联请求参数
     */
    @Operation(summary = "为班级添加老师", description = "为班级添加老师")
    @PostMapping("/teacher")
    public void addTeachersToCourse(@Valid @RequestBody CourseTeacherReq req) {
        courseTeacherService.addTeachersToCourse(req);
    }

    /**
     * 从班级移除老师
     *
     * @param courseId  班级ID
     * @param teacherId 老师ID
     */
    @Operation(summary = "从班级移除老师", description = "从班级移除老师")
    @DeleteMapping("/teacher/{courseId}/{teacherId}")
    public void removeTeacherFromCourse(@PathVariable Long courseId, @PathVariable Long teacherId) {
        courseTeacherService.removeTeacherFromCourse(courseId, teacherId);
    }

    /**
     * 获取班级的老师列表
     *
     * @param courseId 班级ID
     * @return 老师列表
     */
    @Operation(summary = "获取班级的老师列表", description = "获取班级的老师列表")
    @GetMapping("/teacher/{courseId}")
    public List<CourseTeacherResp> listTeachersByCourseId(@PathVariable Long courseId) {
        return courseTeacherService.listTeachersByCourseId(courseId);
    }

    /**
     * 为班级添加学生
     *
     * @param req 班级学生关联请求参数
     */
    @Operation(summary = "为班级添加学生", description = "为班级添加学生")
    @PostMapping("/student")
    public void addStudentsToCourse(@Valid @RequestBody CourseStudentReq req) {
        courseStudentService.addStudentsToCourse(req);
    }

    /**
     * 从班级移除学生
     *
     * @param courseId  班级ID
     * @param studentId 学生ID
     */
    @Operation(summary = "从班级移除学生", description = "从班级移除学生")
    @DeleteMapping("/student/{courseId}/{studentId}")
    public void removeStudentFromCourse(@PathVariable Long courseId, @PathVariable Long studentId) {
        courseStudentService.removeStudentFromCourse(courseId, studentId);
    }

    /**
     * 获取班级的学生列表
     *
     * @param courseId 班级ID
     * @return 学生列表
     */
    @Operation(summary = "获取班级的学生列表", description = "获取班级的学生列表")
    @GetMapping("/student/{courseId}")
    public List<CourseStudentResp> listStudentsByCourseId(@PathVariable Long courseId) {
        return courseStudentService.listStudentsByCourseId(courseId);
    }

    /**
     * 获取班级的课节列表
     *
     * @param courseId 班级ID
     * @return 课节列表
     */
    @Operation(summary = "获取班级的课节列表", description = "获取班级的课节列表")
    @GetMapping("/lesson/{courseId}")
    public List<LessonResp> listLessonsByCourseId(@PathVariable Long courseId) {
        return lessonService.listByCourseId(courseId);
    }

    /**
     * 获取班级的固定课时间列表
     *
     * @param courseId 班级ID
     * @return 固定时间列表
     */
    @Operation(summary = "获取班级的固定课时间列表", description = "获取班级的固定课时间列表")
    @GetMapping("/schedule/{courseId}")
    public List<CourseScheduleResp> listSchedulesByCourseId(@PathVariable Long courseId) {
        return courseScheduleService.listSchedulesByCourseId(courseId);
    }

    /**
     * 获取固定课时间详情
     *
     * @param id 固定时间ID
     * @return 固定时间信息
     */
    @Operation(summary = "获取固定课时间详情", description = "获取固定课时间详情")
    @GetMapping("/schedule/detail/{id}")
    public CourseScheduleResp getScheduleById(@PathVariable Long id) {
        return courseScheduleService.getById(id);
    }

    /**
     * 创建固定课时间
     *
     * @param req 固定时间请求参数
     * @return 固定时间ID
     */
    @Operation(summary = "创建固定课时间", description = "创建固定课时间")
    @PostMapping("/schedule")
    public Long createSchedule(@Valid @RequestBody CourseScheduleReq req) {
        return courseScheduleService.create(req);
    }

    /**
     * 更新固定课时间
     *
     * @param id  固定时间ID
     * @param req 固定时间请求参数
     */
    @Operation(summary = "更新固定课时间", description = "更新固定课时间")
    @PutMapping("/schedule/{id}")
    public void updateSchedule(@PathVariable Long id, @Valid @RequestBody CourseScheduleReq req) {
        courseScheduleService.update(id, req);
    }

    /**
     * 删除固定课时间
     *
     * @param id 固定时间ID
     */
    @Operation(summary = "删除固定课时间", description = "删除固定课时间")
    @DeleteMapping("/schedule/{id}")
    public void deleteSchedule(@PathVariable Long id) {
        courseScheduleService.delete(id);
    }

    /**
     * 批量删除固定课时间
     *
     * @param ids 固定时间ID列表
     */
    @Operation(summary = "批量删除固定课时间", description = "批量删除固定课时间")
    @DeleteMapping("/schedule/batch")
    public void deleteScheduleBatch(@RequestBody List<Long> ids) {
        courseScheduleService.deleteBatch(ids);
    }

    /**
     * 批量排课
     * 根据周课表模板自动生成指定周数的课程，并对接 ClassIn
     *
     * @param req 批量排课请求参数
     * @return 批量排课结果
     */
    @Operation(summary = "批量排课", description = "根据周课表模板批量生成课程")
    @PostMapping("/batch-schedule")
    public BatchScheduleResp batchSchedule(@Valid @RequestBody BatchScheduleReq req) {
        return baseService.batchScheduleLessons(req);
    }

    /**
     * 检查排课状态
     * 根据周课表模板检查指定周数的课程排课情况
     *
     * @param req 检查请求参数
     * @return 排课状态检查结果
     */
    @Operation(summary = "检查排课状态", description = "检查指定条件下的排课情况")
    @PostMapping("/check-schedule")
    public CheckScheduleResp checkSchedule(@Valid @RequestBody BatchScheduleReq req) {
        return baseService.checkScheduleStatus(req);
    }

}