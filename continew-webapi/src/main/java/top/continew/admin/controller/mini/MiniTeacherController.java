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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import top.continew.admin.common.satoken.StpMiniUtil;
import top.continew.admin.education.model.query.SlotQuery;
import top.continew.admin.education.model.req.TeacherRegisterReq;
import top.continew.admin.education.model.req.TeacherReq;
import top.continew.admin.education.model.resp.SlotResp;
import top.continew.admin.education.model.resp.TeacherResp;
import top.continew.admin.education.model.resp.TeacherPublicResp;
import top.continew.admin.education.service.BookingService;
import top.continew.admin.education.service.FavoriteService;
import top.continew.admin.education.service.SlotService;
import top.continew.admin.education.service.TeacherService;
import top.continew.starter.web.model.R;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 小程序教师 API
 *
 * @author donnie
 * @since 2025/12/28
 */
@Tag(name = "小程序教师 API")
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mini/teacher")
public class MiniTeacherController {

    private static final Logger log = LoggerFactory.getLogger(MiniTeacherController.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final TeacherService teacherService;
    private final SlotService slotService;
    private final BookingService bookingService;
    private final FavoriteService favoriteService;
    private final top.continew.admin.education.mapper.TeacherAgentMapper teacherAgentMapper;

    @SaIgnore
    @GetMapping("/active")
    @Operation(summary = "分页查询活跃教师列表", description = "查询 status=1 且 is_show=1 的教师，支持姓名模糊查询、按指定日期时间范围筛选和分页")
    public R<Map<String, Object>> listActiveTeachers(@RequestParam(required = false) String name,
                                                     @RequestParam(required = false) String startDate,
                                                     @RequestParam(required = false) String startTimeFrom,
                                                     @RequestParam(required = false) String startTimeTo,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "10") int pageSize,
                                                     @RequestParam(required = false) Long studentId) {
        Map<String, Object> result = teacherService
            .listActiveTeachersPage(name, startDate, startTimeFrom, startTimeTo, page, pageSize);

        // 如果提供了学生ID，添加收藏状态
        if (studentId != null) {
            @SuppressWarnings("unchecked") List<TeacherResp> teachers = (List<TeacherResp>)result.get("list");
            if (teachers != null && !teachers.isEmpty()) {
                List<Long> favoriteTeacherIds = favoriteService.getFavoriteResourceIds(studentId, "teacher");
                for (TeacherResp teacher : teachers) {
                    teacher.setIsFavorite(favoriteTeacherIds.contains(teacher.getId()));
                }
            }
        }

        return R.ok(result);
    }

    @SaIgnore
    @GetMapping("/search")
    @Operation(summary = "搜索教师", description = "根据关键字（姓名或手机号）搜索启用状态的教师")
    public List<TeacherResp> search(@RequestParam String keyword) {
        return teacherService.searchTeachers(keyword);
    }

    @SaIgnore
    @GetMapping("/{id}")
    @Operation(summary = "查询教师详情", description = "根据教师ID查询教师详细信息（学生端，不包含敏感信息）")
    public TeacherPublicResp getTeacher(@PathVariable Long id) {
        return teacherService.getPublicInfo(id);
    }

    @SaIgnore
    @GetMapping("/{teacherId}/available-dates")
    @Operation(summary = "获取教师可约日期统计", description = "获取教师未来指定天数内的可约日期统计信息")
    public R<List<Map<String, Object>>> getAvailableDates(@PathVariable Long teacherId,
                                                          @RequestParam(defaultValue = "14") Integer days) {
        log.info("获取教师可约日期统计, 教师ID: {}, 天数: {}", teacherId, days);

        try {
            List<Map<String, Object>> result = new ArrayList<>();
            LocalDate today = LocalDate.now();

            // 生成未来指定天数的日期
            for (int i = 0; i < days; i++) {
                LocalDate date = today.plusDays(i);
                String dateStr = date.format(DATE_FORMATTER);

                // 查询该日期的可约时间段
                SlotQuery query = new SlotQuery();
                query.setTeacherId(teacherId);
                query.setStartDate(dateStr);
                query.setStatus(1); // 只查询启用状态的时间段

                List<SlotResp> slots = slotService.list(query, null);

                // 过滤掉已被预约的时间段
                List<SlotResp> availableSlots = new ArrayList<>();
                if (slots != null && !slots.isEmpty()) {
                    List<Long> slotIds = slots.stream().map(SlotResp::getId).collect(Collectors.toList());
                    Map<Long, List<String>> bookedSlotsMap = bookingService.findStudentNamesBySlotIds(slotIds);

                    // 只保留未被预约的时间段
                    for (SlotResp slot : slots) {
                        List<String> studentNames = bookedSlotsMap.get(slot.getId());
                        if (studentNames == null || studentNames.isEmpty()) {
                            availableSlots.add(slot);
                        }
                    }
                }

                Map<String, Object> dateInfo = new HashMap<>();
                dateInfo.put("date", date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                dateInfo.put("available", !availableSlots.isEmpty());
                dateInfo.put("availableSlots", availableSlots.size());

                result.add(dateInfo);
            }

            log.info("获取教师可约日期统计完成, 教师ID: {}, 返回{}天数据", teacherId, result.size());
            return R.ok(result);

        } catch (Exception e) {
            log.error("获取教师可约日期统计失败, 教师ID: {}", teacherId, e);
            return R.fail("500", "获取可约日期失败");
        }
    }

    @SaIgnore
    @PostMapping("/batch/available-dates")
    @Operation(summary = "批量获取教师可用日期统计", description = "批量获取多个教师的可用日期统计信息，优化性能")
    public R<Map<Long, Map<String, Object>>> getBatchAvailableDates(@RequestBody List<Long> teacherIds,
                                                                    @RequestParam(defaultValue = "2") Integer days) {
        log.info("批量获取教师可约日期统计, 教师数量: {}, 天数: {}", teacherIds.size(), days);

        try {
            Map<Long, Map<String, Object>> result = new HashMap<>();
            LocalDate today = LocalDate.now();
            LocalDate tomorrow = today.plusDays(1);

            // 为每个教师计算可用日期统计
            for (Long teacherId : teacherIds) {
                Map<String, Object> teacherStats = new HashMap<>();

                // 计算今天的可约数量
                int todaySlots = getAvailableSlotsForDate(teacherId, today);
                // 计算明天的可约数量
                int tomorrowSlots = getAvailableSlotsForDate(teacherId, tomorrow);

                teacherStats.put("today", todaySlots);
                teacherStats.put("tomorrow", tomorrowSlots);

                result.put(teacherId, teacherStats);
            }

            log.info("批量获取教师可约日期统计完成, 处理了{}个教师", teacherIds.size());
            return R.ok(result);

        } catch (Exception e) {
            log.error("批量获取教师可约日期统计失败, 教师IDs: {}", teacherIds, e);
            return R.fail("500", "批量获取可约日期失败");
        }
    }

    /**
     * 获取指定教师在指定日期的可约时间段数量
     */
    private int getAvailableSlotsForDate(Long teacherId, LocalDate date) {
        try {
            String dateStr = date.format(DATE_FORMATTER);

            // 查询该日期的时间段
            SlotQuery query = new SlotQuery();
            query.setTeacherId(teacherId);
            query.setStartDate(dateStr);
            query.setStatus(1); // 只查询启用状态的时间段

            List<SlotResp> slots = slotService.list(query, null);

            if (slots == null || slots.isEmpty()) {
                return 0;
            }

            // 查询已预约的时间段
            List<Long> slotIds = slots.stream().map(SlotResp::getId).collect(Collectors.toList());
            Map<Long, List<String>> bookedSlotsMap = bookingService.findStudentNamesBySlotIds(slotIds);

            // 计算可用的时间段数量
            int availableCount = 0;
            for (SlotResp slot : slots) {
                List<String> studentNames = bookedSlotsMap.get(slot.getId());
                if (studentNames == null || studentNames.isEmpty()) {
                    availableCount++;
                }
            }

            return availableCount;

        } catch (Exception e) {
            log.error("获取教师{}在日期{}的可约时间段数量失败", teacherId, date, e);
            return 0;
        }
    }

    @SaIgnore
    @GetMapping("/{teacherId}/slots")
    @Operation(summary = "获取教师指定日期的时间段", description = "获取教师在指定日期的所有可约时间段")
    public R<List<Map<String, Object>>> getSlots(@PathVariable Long teacherId, @RequestParam String date) {
        log.info("获取教师时间段, 教师ID: {}, 日期: {}", teacherId, date);

        try {
            // 将 YYYY-MM-DD 格式转换为 YYYYMMDD 格式
            String formattedDate = date.replace("-", "");

            // 查询该日期的时间段
            SlotQuery query = new SlotQuery();
            query.setTeacherId(teacherId);
            query.setStartDate(formattedDate);
            query.setStatus(1); // 只查询启用状态的时间段

            List<SlotResp> slots = slotService.list(query, null);
            List<Map<String, Object>> result = new ArrayList<>();

            if (slots != null && !slots.isEmpty()) {
                // 查询预约信息
                List<Long> slotIds = slots.stream().map(SlotResp::getId).collect(Collectors.toList());
                Map<Long, List<String>> bookedSlotsMap = bookingService.findStudentNamesBySlotIds(slotIds);

                // 转换为前端需要的格式
                for (SlotResp slot : slots) {
                    Map<String, Object> slotInfo = new HashMap<>();
                    slotInfo.put("id", slot.getId());
                    slotInfo.put("startTime", slot.getStartTime());
                    slotInfo.put("duration", slot.getDuration());

                    // 检查是否已被预约
                    List<String> studentNames = bookedSlotsMap.get(slot.getId());
                    boolean isBooked = studentNames != null && !studentNames.isEmpty();

                    slotInfo.put("status", isBooked ? "BOOKED" : "AVAILABLE");
                    slotInfo.put("available", !isBooked);

                    if (isBooked) {
                        slotInfo.put("studentNames", studentNames);
                    }

                    result.add(slotInfo);
                }
            }

            log.info("获取教师时间段完成, 教师ID: {}, 日期: {}, 返回{}个时间段", teacherId, date, result.size());
            return R.ok(result);

        } catch (Exception e) {
            log.error("获取教师时间段失败, 教师ID: {}, 日期: {}", teacherId, date, e);
            return R.fail("500", "获取时间段失败");
        }
    }

    @SaIgnore
    @PostMapping("/register")
    @Operation(summary = "教师注册", description = "新教师提交注册申请")
    public R<String> register(@Validated @RequestBody TeacherRegisterReq req) {
        log.info("教师注册请求: 姓名={}, 手机号={}", req.getName(), req.getPhone());

        try {
            Long teacherId = teacherService.register(req);
            log.info("教师注册成功, ID: {}", teacherId);
            return R.ok(teacherId + "", "注册成功，您现在可以使用手机号登录");
        } catch (RuntimeException e) {
            log.error("教师注册失败: {}", e.getMessage());
            return R.fail("400", e.getMessage());
        } catch (Exception e) {
            log.error("教师注册异常", e);
            return R.fail("500", "注册失败，请稍后重试");
        }
    }

    // ==================== 课堂教师管理 API ====================

    @PostMapping
    @Operation(summary = "创建教师", description = "在课堂中创建新教师，保存到edu_teacher和edu_teacher_agent表")
    public R<Long> createTeacher(@Validated @RequestBody TeacherReq req) {
        log.info("创建教师请求: 姓名={}, 手机号={}, 代理商={}", req.getName(), req.getPhone(), req.getAgentCodes());

        try {
            Long teacherId = teacherService.create(req);
            log.info("创建教师成功, ID: {}", teacherId);
            return R.ok(teacherId);
        } catch (RuntimeException e) {
            log.error("创建教师失败: {}", e.getMessage());
            return R.fail("400", e.getMessage());
        } catch (Exception e) {
            log.error("创建教师异常", e);
            return R.fail("500", "创建失败，请稍后重试");
        }
    }

    @GetMapping
    @Operation(summary = "查询教师列表", description = "查询课堂教师列表，仅返回当前用户所属代理商的教师")
    public R<List<TeacherResp>> listTeachers(@RequestParam(required = false) String name) {
        log.info("查询教师列表: name={}", name);

        try {
            // 获取当前登录教师的ID（使用 StpMiniUtil）
            Long teacherId = StpMiniUtil.getLoginIdAsLong();

            // 获取当前教师的信息，从中获取agentCode
            top.continew.admin.education.model.entity.TeacherDO currentTeacher = teacherService.getById(teacherId);

            if (currentTeacher == null) {
                log.error("未找到当前登录教师信息, teacherId={}", teacherId);
                return R.fail("401", "用户信息不存在");
            }

            // 从 edu_teacher_agent 表查询当前教师关联的代理商列表（仅查询 is_admin=1 的记录）
            LambdaQueryWrapper<top.continew.admin.education.model.entity.TeacherAgentDO> wrapper = Wrappers
                .lambdaQuery(top.continew.admin.education.model.entity.TeacherAgentDO.class)
                .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getTeacherId, teacherId)
                .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getStatus, 1)
                .eq(top.continew.admin.education.model.entity.TeacherAgentDO::getIsAdmin, 1);

            List<top.continew.admin.education.model.entity.TeacherAgentDO> relations = teacherAgentMapper.selectList(wrapper);

            if (relations == null || relations.isEmpty()) {
                log.warn("当前教师未关联任何代理商或不是管理员, teacherId={}", teacherId);
                return R.ok(new ArrayList<>());
            }

            // 使用第一个代理商编码查询（假设教师主要属于第一个代理商）
            String agentCode = relations.get(0).getAgentCode();
            log.info("使用代理商编码查询教师列表: agentCode={}", agentCode);

            List<TeacherResp> teachers = teacherService.listByAgentCode(agentCode, name);
            log.info("查询教师列表成功, 数量: {}", teachers.size());
            return R.ok(teachers);
        } catch (Exception e) {
            log.error("查询教师列表失败", e);
            return R.fail("500", "查询失败");
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新教师", description = "更新教师信息")
    public R<Void> updateTeacher(@PathVariable Long id, @Validated @RequestBody TeacherReq req) {
        log.info("更新教师请求: ID={}, 姓名={}, 手机号={}", id, req.getName(), req.getPhone());

        try {
            teacherService.update(req, id);
            log.info("更新教师成功, ID: {}", id);
            return R.ok();
        } catch (RuntimeException e) {
            log.error("更新教师失败: {}", e.getMessage());
            return R.fail("400", e.getMessage());
        } catch (Exception e) {
            log.error("更新教师异常", e);
            return R.fail("500", "更新失败，请稍后重试");
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除教师", description = "删除教师")
    public R<Void> deleteTeacher(@PathVariable Long id) {
        log.info("删除教师请求: ID={}", id);

        try {
            teacherService.delete(java.util.Collections.singletonList(id));
            log.info("删除教师成功, ID: {}", id);
            return R.ok();
        } catch (RuntimeException e) {
            log.error("删除教师失败: {}", e.getMessage());
            return R.fail("400", e.getMessage());
        } catch (Exception e) {
            log.error("删除教师异常", e);
            return R.fail("500", "删除失败，请稍后重试");
        }
    }
}
