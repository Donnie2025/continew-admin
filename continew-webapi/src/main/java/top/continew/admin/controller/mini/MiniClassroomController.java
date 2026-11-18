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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.dreamlu.mica.core.result.R;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import top.continew.admin.common.satoken.StpMiniUtil;
import top.continew.admin.education.mapper.TeacherAgentMapper;
import top.continew.admin.education.model.entity.TeacherAgentDO;
import top.continew.admin.education.model.req.StudentReq;
import top.continew.admin.education.service.ClassroomService;
import top.continew.admin.education.service.StudentService;
import top.continew.admin.education.model.resp.TeacherSimpleResp;
import top.continew.admin.education.model.resp.StudentSimpleResp;
import top.continew.starter.core.exception.BadRequestException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import java.util.List;
import java.util.Map;

/**
 * 小程序教室管理 API
 *
 * @author don
 * @since 2026/11/07
 */
@Slf4j
@Tag(name = "小程序教室管理 API")
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mini/classroom")
public class MiniClassroomController {

    private final ClassroomService classroomService;
    private final StudentService studentService;
    private final TeacherAgentMapper teacherAgentMapper;

    @Operation(summary = "获取教师列表", description = "获取当前登录教师管理的代理商下的所有教师")
    @GetMapping("/teachers")
    public List<TeacherSimpleResp> getTeachers() {
        return classroomService.getTeachersByAdminAgents();
    }

    @Operation(summary = "获取学生列表", description = "获取当前登录教师管理的代理商下的所有学生")
    @GetMapping("/students")
    public List<StudentSimpleResp> getStudents() {
        return classroomService.getStudentsByAdminAgents();
    }

    @Operation(summary = "创建学生", description = "在当前教师管理的代理商下创建学生")
    @PostMapping("/students")
    public R<String> createStudent(@Valid @RequestBody Map<String, String> request) {
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();

        // 获取当前教师作为管理员的第一个代理商
        LambdaQueryWrapper<TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)
            .eq(TeacherAgentDO::getStatus, 1)
            .last("LIMIT 1");

        TeacherAgentDO adminRelation = teacherAgentMapper.selectOne(wrapper);

        if (adminRelation == null) {
            throw new BadRequestException("您没有管理员权限");
        }

        // 构建StudentReq
        StudentReq req = new StudentReq();
        req.setName(request.get("nickname"));  // 前端传nickname，后端使用name
        req.setPhone(request.get("phone"));
        req.setAgentCode(adminRelation.getAgentCode());

        studentService.create(req);
        return R.success("学生创建成功");
    }

    @Operation(summary = "修改学生姓名", description = "修改学生姓名并同步到ClassIn平台")
    @PutMapping("/students/{id}/name")
    public R<String> updateStudentName(@Parameter(description = "学生ID") @PathVariable Long id,
                                       @Parameter(description = "新姓名") @RequestParam String newName) {
        boolean success = studentService.updateStudentNameAndSyncClassin(id, newName);
        if (success) {
            return R.success("学生姓名修改成功");
        } else {
            return R.fail("学生姓名修改失败");
        }
    }
}
