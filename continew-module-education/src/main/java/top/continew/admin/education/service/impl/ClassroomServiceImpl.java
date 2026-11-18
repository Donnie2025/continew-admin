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
import top.continew.admin.common.satoken.StpMiniUtil;
import top.continew.admin.education.mapper.TeacherAgentMapper;
import top.continew.admin.education.mapper.TeacherMapper;
import top.continew.admin.education.mapper.StudentMapper;
import top.continew.admin.education.model.entity.TeacherAgentDO;
import top.continew.admin.education.model.entity.TeacherDO;
import top.continew.admin.education.model.entity.StudentDO;
import top.continew.admin.education.model.resp.TeacherSimpleResp;
import top.continew.admin.education.model.resp.StudentSimpleResp;
import top.continew.admin.education.service.ClassroomService;
import top.continew.starter.core.exception.BadRequestException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 教室管理业务实现
 *
 * @author don
 * @since 2026/11/07
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClassroomServiceImpl implements ClassroomService {

    private final TeacherAgentMapper teacherAgentMapper;
    private final TeacherMapper teacherMapper;
    private final StudentMapper studentMapper;

    @Override
    public List<TeacherSimpleResp> getTeachersByAdminAgents() {
        // 1. 获取当前登录教师ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("获取教师列表 - 当前登录教师ID: {}", currentTeacherId);

        // 2. 查询当前教师作为管理员的代理商列表
        LambdaQueryWrapper<TeacherAgentDO> adminWrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)
            .eq(TeacherAgentDO::getStatus, 1);

        List<TeacherAgentDO> adminRelations = teacherAgentMapper.selectList(adminWrapper);

        if (adminRelations.isEmpty()) {
            log.warn("当前教师不是任何代理商的管理员: teacherId={}", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        List<String> adminAgentCodes = adminRelations.stream()
            .map(TeacherAgentDO::getAgentCode)
            .collect(Collectors.toList());

        log.info("当前教师的管理员代理商: {}", adminAgentCodes);

        // 3. 查询这些代理商下的所有教师关联记录
        LambdaQueryWrapper<TeacherAgentDO> teacherWrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .in(TeacherAgentDO::getAgentCode, adminAgentCodes)
            .eq(TeacherAgentDO::getStatus, 1)
            .orderByAsc(TeacherAgentDO::getSort);

        List<TeacherAgentDO> teacherRelations = teacherAgentMapper.selectList(teacherWrapper);

        // 4. 提取教师ID列表（去重）
        List<Long> teacherIds = teacherRelations.stream()
            .map(TeacherAgentDO::getTeacherId)
            .distinct()
            .collect(Collectors.toList());

        if (teacherIds.isEmpty()) {
            log.info("管理员代理商下没有教师");
            return new ArrayList<>();
        }

        // 5. 查询教师详细信息
        List<TeacherDO> teachers = teacherMapper.selectBatchIds(teacherIds);

        // 6. 构建教师ID到代理商编码的映射
        Map<Long, List<String>> teacherAgentMap = teacherRelations.stream()
            .collect(Collectors.groupingBy(
                TeacherAgentDO::getTeacherId,
                Collectors.mapping(TeacherAgentDO::getAgentCode, Collectors.toList())
            ));

        // 7. 转换为响应对象
        List<TeacherSimpleResp> result = teachers.stream()
            .map(teacher -> {
                TeacherSimpleResp resp = new TeacherSimpleResp();
                resp.setId(teacher.getId());
                resp.setName(teacher.getName());
                resp.setNickname(teacher.getName()); // 使用 name 作为 nickname
                resp.setPhone(teacher.getPhone());
                resp.setAvatar(teacher.getAvatar());
                resp.setAgentCodes(teacherAgentMap.getOrDefault(teacher.getId(), new ArrayList<>()));
                return resp;
            })
            .collect(Collectors.toList());

        log.info("返回教师列表数量: {}", result.size());

        return result;
    }

    @Override
    public List<StudentSimpleResp> getStudentsByAdminAgents() {
        // 1. 获取当前登录教师ID
        Long currentTeacherId = StpMiniUtil.getLoginIdAsLong();
        log.info("获取学生列表 - 当前登录教师ID: {}", currentTeacherId);

        // 2. 查询当前教师作为管理员的代理商列表
        LambdaQueryWrapper<TeacherAgentDO> adminWrapper = Wrappers
            .lambdaQuery(TeacherAgentDO.class)
            .eq(TeacherAgentDO::getTeacherId, currentTeacherId)
            .eq(TeacherAgentDO::getIsAdmin, 1)
            .eq(TeacherAgentDO::getStatus, 1);

        List<TeacherAgentDO> adminRelations = teacherAgentMapper.selectList(adminWrapper);

        if (adminRelations.isEmpty()) {
            log.warn("当前教师不是任何代理商的管理员: teacherId={}", currentTeacherId);
            throw new BadRequestException("您没有管理员权限");
        }

        List<String> adminAgentCodes = adminRelations.stream()
            .map(TeacherAgentDO::getAgentCode)
            .collect(Collectors.toList());

        log.info("当前教师的管理员代理商: {}", adminAgentCodes);

        // 3. 查询这些代理商下的所有学生
        LambdaQueryWrapper<StudentDO> studentWrapper = Wrappers
            .lambdaQuery(StudentDO.class)
            .in(StudentDO::getAgentCode, adminAgentCodes)
            .eq(StudentDO::getStatus, 1)
            .orderByDesc(StudentDO::getCreateTime);

        List<StudentDO> students = studentMapper.selectList(studentWrapper);

        if (students.isEmpty()) {
            log.info("管理员代理商下没有学生");
            return new ArrayList<>();
        }

        // 4. 转换为响应对象
        List<StudentSimpleResp> result = students.stream()
            .map(student -> {
                StudentSimpleResp resp = new StudentSimpleResp();
                resp.setId(student.getId());
                resp.setName(student.getName());
                resp.setNickname(student.getNickname());
                resp.setPhone(student.getPhone());
                resp.setAvatar(student.getAvatar());
                resp.setAgentCode(student.getAgentCode());
                return resp;
            })
            .collect(Collectors.toList());

        log.info("返回学生列表数量: {}", result.size());

        return result;
    }
}
