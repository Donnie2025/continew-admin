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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;

import top.continew.admin.education.enums.UserType;
import top.continew.starter.extension.crud.service.BaseServiceImpl;
import top.continew.admin.education.mapper.TeacherMapper;
import top.continew.admin.education.mapper.SlotMapper;
import top.continew.admin.education.model.entity.SlotDO;
import top.continew.admin.education.model.entity.TeacherDO;
import top.continew.admin.education.model.query.TeacherQuery;
import top.continew.admin.education.model.req.TeacherReq;
import top.continew.admin.education.model.req.TeacherRegisterReq;
import top.continew.admin.education.model.resp.TeacherDetailResp;
import top.continew.admin.education.model.resp.TeacherResp;
import top.continew.admin.education.model.resp.TeacherPublicResp;
import top.continew.admin.education.service.TeacherService;
import top.continew.admin.education.service.TeacherPaymentService;
import top.continew.admin.education.service.CredentialService;
import top.continew.admin.education.model.req.CredentialSetPasswordReq;
import top.continew.admin.common.enums.DisEnableStatusEnum;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.ArrayList;
import cn.hutool.core.util.StrUtil;

/**
 * 教师业务实现
 *
 * @author donnie
 * @since 2025/04/04 18:33
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TeacherServiceImpl extends BaseServiceImpl<TeacherMapper, TeacherDO, TeacherResp, TeacherDetailResp, TeacherQuery, TeacherReq> implements TeacherService {

    private final SlotMapper slotMapper;
    private final TeacherPaymentService teacherPaymentService;
    private final CredentialService credentialService;
    private final top.continew.admin.education.mapper.TeacherAgentMapper teacherAgentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TeacherReq req) {
        Long teacherId = super.create(req);
        // 保存教师-代理商关联关系
        saveTeacherAgentRelations(teacherId, req.getAgentCodes(), req.getAdminAgentCodes());
        return teacherId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(TeacherReq req, Long id) {
        super.update(req, id);
        // 更新教师-代理商关联关系
        saveTeacherAgentRelations(id, req.getAgentCodes(), req.getAdminAgentCodes());
    }

    @Override
    public List<TeacherResp> listActiveTeachers(String name) {
        LambdaQueryWrapper<TeacherDO> queryWrapper = new LambdaQueryWrapper<TeacherDO>().eq(TeacherDO::getStatus, 1)
            .like(name != null && !name.trim().isEmpty(), TeacherDO::getName, name)
            .orderByDesc(TeacherDO::getSort)
            .orderByDesc(TeacherDO::getCreateTime);
        return this.baseMapper.selectList(queryWrapper).stream().map(this::convert).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> listActiveTeachersPage(String name,
                                                      String startDate,
                                                      String startTimeFrom,
                                                      String startTimeTo,
                                                      int page,
                                                      int pageSize) {
        LambdaQueryWrapper<TeacherDO> queryWrapper = new LambdaQueryWrapper<TeacherDO>().eq(TeacherDO::getStatus, 1)
            .eq(TeacherDO::getIsShow, 1)
            .like(name != null && !name.trim().isEmpty(), TeacherDO::getName, name);

        // 按指定日期+时间范围筛选有可约课时的教师
        if (StrUtil.isNotBlank(startDate) && StrUtil.isNotBlank(startTimeFrom)) {
            LambdaQueryWrapper<SlotDO> slotWrapper = new LambdaQueryWrapper<SlotDO>()
                .eq(SlotDO::getStartDate, startDate)
                .ge(SlotDO::getStartTime, startTimeFrom)
                .le(SlotDO::getStartTime, StrUtil.isNotBlank(startTimeTo) ? startTimeTo : startTimeFrom)
                .eq(SlotDO::getStatus, 1);
            List<Long> teacherIds = slotMapper.selectList(slotWrapper)
                .stream()
                .map(SlotDO::getTeacherId)
                .distinct()
                .collect(Collectors.toList());
            if (teacherIds.isEmpty()) {
                Map<String, Object> emptyMap = new HashMap<>();
                emptyMap.put("list", Collections.emptyList());
                emptyMap.put("total", 0L);
                emptyMap.put("page", page);
                emptyMap.put("pageSize", pageSize);
                emptyMap.put("hasMore", false);
                return emptyMap;
            }
            queryWrapper.in(TeacherDO::getId, teacherIds);
        }

        queryWrapper.orderByDesc(TeacherDO::getSort).orderByDesc(TeacherDO::getCreateTime);

        Page<TeacherDO> pageObj = new Page<>(page, pageSize);
        IPage<TeacherDO> result = this.baseMapper.selectPage(pageObj, queryWrapper);

        List<TeacherResp> list = result.getRecords().stream().map(this::convert).collect(Collectors.toList());

        Map<String, Object> map = new HashMap<>();
        map.put("list", list);
        map.put("total", result.getTotal());
        map.put("page", page);
        map.put("pageSize", pageSize);
        map.put("hasMore", (long)page * pageSize < result.getTotal());
        return map;
    }

    @Override
    public TeacherDO getByPhone(String phone) {
        return this.baseMapper.selectByPhone(phone);
    }

    @Override
    public List<TeacherResp> searchTeachers(String keyword) {
        if (StrUtil.isBlank(keyword)) {
            return List.of();
        }

        LambdaQueryWrapper<TeacherDO> queryWrapper = new LambdaQueryWrapper<TeacherDO>()
            .eq(TeacherDO::getStatus, DisEnableStatusEnum.ENABLE.getValue())
            .and(wrapper -> wrapper.like(TeacherDO::getName, keyword).or().like(TeacherDO::getPhone, keyword))
            .orderByDesc(TeacherDO::getSort)
            .orderByDesc(TeacherDO::getCreateTime)
            .last("LIMIT 20"); // 限制返回数量

        return this.baseMapper.selectList(queryWrapper).stream().map(this::convert).collect(Collectors.toList());
    }

    @Override
    protected QueryWrapper<TeacherDO> buildQueryWrapper(TeacherQuery query) {
        // 暂存 name 字段，避免被父类方法处理
        String name = query.getName();
        query.setName(null);

        // 调用父类方法构建查询条件（此时 name 为 null，不会被处理）
        QueryWrapper<TeacherDO> queryWrapper = super.buildQueryWrapper(query);

        // 恢复 name 字段
        query.setName(name);

        // 如果有关键字（姓名或手机号），添加 OR 条件模糊匹配
        if (StrUtil.isNotBlank(name)) {
            queryWrapper.and(w -> w.like("name", name)
                                  .or()
                                  .like("phone", name));
        }

        // 添加默认排序：按sort字段降序排列（数字越大越靠前），如果sort相同则按create_time倒序
        queryWrapper.orderByDesc("sort").orderByDesc("create_time");
        return queryWrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setTop(Long id) {
        TeacherDO teacher = this.baseMapper.selectById(id);
        if (teacher == null) {
            throw new RuntimeException("教师不存在");
        }
        teacher.setSort(1);
        this.baseMapper.updateById(teacher);
    }

    @Override
    public TeacherDO getById(Long id) {
        if (id == null) {
            return null;
        }
        return this.baseMapper.selectById(id);
    }

    @Override
    public TeacherPublicResp getPublicInfo(Long id) {
        TeacherDetailResp detail = this.get(id);
        if (detail == null) {
            return null;
        }
        TeacherPublicResp publicResp = new TeacherPublicResp();
        BeanUtils.copyProperties(detail, publicResp);
        return publicResp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(TeacherRegisterReq req) {
        // Check if phone already exists
        String phoneWithPrefix = req.getPhone();
        if (!phoneWithPrefix.startsWith("0063-")) {
            phoneWithPrefix = "0063-" + phoneWithPrefix;
        }

        TeacherDO existingTeacher = this.getByPhone(phoneWithPrefix);
        if (existingTeacher != null) {
            throw new RuntimeException("该手机号已被注册");
        }

        // Create new teacher entity
        TeacherDO teacher = new TeacherDO();
        teacher.setName(req.getName());
        teacher.setPhone(phoneWithPrefix);
        teacher.setEmail(req.getEmail());
        teacher.setAvatar(req.getAvatar());
        teacher.setVideoUrl(req.getVideoUrl());
        teacher.setDescription(req.getDescription());
        teacher.setGender(req.getGender());

        // Set default values - active immediately, no review required
        teacher.setStatus(1); // 1: active
        teacher.setIsShow(1); // Show to students
        teacher.setIsFixed(0);
        teacher.setScore(5); // Default score
        teacher.setRate(0); // Will be set by admin
        teacher.setShowSalary(0);
        teacher.setSort(999); // Default sort order

        this.baseMapper.insert(teacher);
        log.info("New teacher registered: {} (ID: {}), status: active", teacher.getName(), teacher.getId());

        // Save password to edu_credential table
        if (StrUtil.isNotBlank(req.getPassword())) {
            try {
                CredentialSetPasswordReq passwordReq = new CredentialSetPasswordReq();
                passwordReq.setUserId(teacher.getId());
                passwordReq.setUserType(UserType.TEACHER.getValue());
                passwordReq.setPassword(req.getPassword());
                credentialService.setPassword(passwordReq);
                log.info("Teacher password set successfully for ID: {}", teacher.getId());
            } catch (Exception e) {
                log.error("Failed to set password for teacher ID: {}", teacher.getId(), e);
                // 不抛出异常，密码设置失败不影响注册流程
            }
        }

        // Save payment information if provided
        if (StrUtil.isNotBlank(req.getPaymentChannel())) {
            teacherPaymentService.saveOrUpdate(teacher.getId(), teacher.getName(), req.getPaymentChannel(), req
                .getAccountNumber(), req.getAccountName(), req.getQrCode(), req.getBankName(), 0  // rate starts at 0, will be set by admin
            );
        }

        return teacher.getId();
    }

    /**
     * 将 TeacherDO 转换为 TeacherResp
     *
     * @param entity TeacherDO 实体
     * @return TeacherResp 响应对象
     */
    private TeacherResp convert(TeacherDO entity) {
        if (entity == null) {
            return null;
        }
        TeacherResp resp = new TeacherResp();
        BeanUtils.copyProperties(entity, resp);
        // 填充代理商编码列表
        resp.setAgentCodes(getTeacherAgentCodes(entity.getId()));
        // 填充管理员代理商编码列表
        resp.setAdminAgentCodes(getTeacherAdminAgentCodes(entity.getId()));
        return resp;
    }

    /**
     * 保存教师-代理商关联关系
     *
     * @param teacherId       教师ID
     * @param agentCodes      代理商编码列表
     * @param adminAgentCodes 管理员代理商编码列表
     */
    private void saveTeacherAgentRelations(Long teacherId, List<String> agentCodes, List<String> adminAgentCodes) {
        if (teacherId == null) {
            return;
        }

        // 如果 agentCodes 为 null，表示不修改关联关系，直接返回
        if (agentCodes == null) {
            log.info("agentCodes 为 null，跳过更新教师-代理商关联关系, teacherId={}", teacherId);
            return;
        }

        // 1. 删除旧的关联关系
        LambdaQueryWrapper<top.continew.admin.education.model.entity.TeacherAgentDO> deleteWrapper = Wrappers
            .lambdaQuery(top.continew.admin.education.model.entity.TeacherAgentDO.class)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getTeacherId, teacherId);
        teacherAgentMapper.delete(deleteWrapper);

        // 2. 保存新的关联关系
        if (!agentCodes.isEmpty()) {
            // 查询教师信息以获取教师名称
            TeacherDO teacher = baseMapper.selectById(teacherId);
            String teacherName = teacher != null ? teacher.getName() : null;

            int sort = 0;
            for (String agentCode : agentCodes) {
                if (StrUtil.isNotBlank(agentCode)) {
                    top.continew.admin.education.model.entity.TeacherAgentDO teacherAgent = new top.continew.admin.education.model.entity.TeacherAgentDO();
                    teacherAgent.setTeacherId(teacherId);
                    teacherAgent.setTeacherName(teacherName);
                    teacherAgent.setAgentCode(agentCode);
                    teacherAgent.setSort(sort++);
                    teacherAgent.setStatus(1);
                    // 判断是否为管理员
                    teacherAgent.setIsAdmin(adminAgentCodes != null && adminAgentCodes.contains(agentCode) ? 1 : 0);
                    teacherAgentMapper.insert(teacherAgent);
                }
            }
        }
    }

    /**
     * 查询教师的代理商编码列表
     *
     * @param teacherId 教师ID
     * @return 代理商编码列表
     */
    private List<String> getTeacherAgentCodes(Long teacherId) {
        if (teacherId == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<top.continew.admin.education.model.entity.TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(top.continew.admin.education.model.entity.TeacherAgentDO.class)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getTeacherId, teacherId)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getStatus, 1)
            .orderByAsc(top.continew.admin.education.model.entity.TeacherAgentDO::getSort);

        List<top.continew.admin.education.model.entity.TeacherAgentDO> relations = teacherAgentMapper.selectList(wrapper);
        return relations.stream()
            .map(top.continew.admin.education.model.entity.TeacherAgentDO::getAgentCode)
            .collect(Collectors.toList());
    }

    /**
     * 查询教师的管理员代理商编码列表
     *
     * @param teacherId 教师ID
     * @return 管理员代理商编码列表
     */
    private List<String> getTeacherAdminAgentCodes(Long teacherId) {
        if (teacherId == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<top.continew.admin.education.model.entity.TeacherAgentDO> wrapper = Wrappers
            .lambdaQuery(top.continew.admin.education.model.entity.TeacherAgentDO.class)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getTeacherId, teacherId)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getStatus, 1)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getIsAdmin, 1)
            .orderByAsc(top.continew.admin.education.model.entity.TeacherAgentDO::getSort);

        List<top.continew.admin.education.model.entity.TeacherAgentDO> relations = teacherAgentMapper.selectList(wrapper);
        return relations.stream()
            .map(top.continew.admin.education.model.entity.TeacherAgentDO::getAgentCode)
            .collect(Collectors.toList());
    }

    @Override
    public List<TeacherResp> listByAgentCode(String agentCode, String name) {
        if (StrUtil.isBlank(agentCode)) {
            return new ArrayList<>();
        }

        // 1. 从 edu_teacher_agent 表中查询该代理商关联的教师ID列表
        LambdaQueryWrapper<top.continew.admin.education.model.entity.TeacherAgentDO> agentWrapper = Wrappers
            .lambdaQuery(top.continew.admin.education.model.entity.TeacherAgentDO.class)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getAgentCode, agentCode)
            .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getStatus, 1);

        List<top.continew.admin.education.model.entity.TeacherAgentDO> relations = teacherAgentMapper
            .selectList(agentWrapper);

        if (relations == null || relations.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> teacherIds = relations.stream()
            .map(top.continew.admin.education.model.entity.TeacherAgentDO::getTeacherId)
            .collect(Collectors.toList());

        // 2. 查询教师详细信息
        LambdaQueryWrapper<TeacherDO> teacherWrapper = Wrappers.lambdaQuery(TeacherDO.class)
            .in(TeacherDO::getId, teacherIds)
            .eq(TeacherDO::getStatus, DisEnableStatusEnum.ENABLE.getValue());

        // 如果提供了姓名，添加模糊查询条件
        if (StrUtil.isNotBlank(name)) {
            teacherWrapper.like(TeacherDO::getName, name);
        }

        teacherWrapper.orderByAsc(TeacherDO::getSort);

        List<TeacherDO> teachers = baseMapper.selectList(teacherWrapper);

        // 3. 转换为响应对象
        return teachers.stream().map(this::convert).collect(Collectors.toList());
    }
}