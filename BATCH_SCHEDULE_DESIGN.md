# 批量排课功能设计方案

## 1. 功能概述

### 1.1 需求描述
为班级管理系统新增批量排课功能，用户可以选择一个或多个班级，设置排课起始时间（周一）和循环周数，系统自动根据周课表模板（`edu_course_schedule`）生成实际课程（`edu_lesson`），并同步到 ClassIn 平台。

### 1.2 核心功能
- 基于周课表模板批量生成实际课程
- 支持多班级同时排课
- 支持自定义循环周数
- 自动对接 ClassIn API 创建课堂
- 冲突检测和反馈机制

## 2. 数据模型设计

### 2.1 请求模型

**BatchScheduleReq.java**
```java
@Data
@Schema(description = "批量排课请求")
public class BatchScheduleReq implements Serializable {
    
    @Schema(description = "班级ID列表", requiredMode = REQUIRED)
    @NotEmpty(message = "班级ID列表不能为空")
    private List<Long> courseIds;
    
    @Schema(description = "排课开始日期（必须是周一）", example = "2026-11-17", requiredMode = REQUIRED)
    @NotNull(message = "开始日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;
    
    @Schema(description = "循环周数", example = "4", requiredMode = REQUIRED)
    @NotNull(message = "循环周数不能为空")
    @Min(value = 1, message = "循环周数至少为1周")
    @Max(value = 52, message = "循环周数不能超过52周")
    private Integer weekCount;
    
    @Schema(description = "是否检查冲突", example = "true")
    private Boolean checkConflict = true;
}
```

### 2.2 响应模型

**BatchScheduleResp.java**
```java
@Data
@Schema(description = "批量排课响应")
public class BatchScheduleResp implements Serializable {
    
    @Schema(description = "成功创建的课程数量")
    private Integer successCount;
    
    @Schema(description = "失败数量")
    private Integer failCount;
    
    @Schema(description = "总共需要创建的课程数")
    private Integer totalSchedules;
    
    @Schema(description = "冲突课程列表")
    private List<ConflictInfo> conflictLessons;
    
    @Schema(description = "成功创建的课程摘要")
    private List<LessonSummary> createdLessons;
}
```

**ConflictInfo.java**
```java
@Data
@Schema(description = "冲突信息")
public class ConflictInfo implements Serializable {
    
    @Schema(description = "班级ID")
    private Long courseId;
    
    @Schema(description = "班级名称")
    private String courseName;
    
    @Schema(description = "周课表ID")
    private Long scheduleId;
    
    @Schema(description = "冲突时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime conflictTime;
    
    @Schema(description = "冲突原因")
    private String conflictReason;
    
    @Schema(description = "教师名称")
    private String teacherName;
}
```

**LessonSummary.java**
```java
@Data
@Schema(description = "课程摘要")
public class LessonSummary implements Serializable {
    
    @Schema(description = "课程ID")
    private Long lessonId;
    
    @Schema(description = "班级名称")
    private String courseName;
    
    @Schema(description = "教师名称")
    private String teacherName;
    
    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    
    @Schema(description = "课程名称")
    private String lessonName;
}
```

## 3. API 接口设计

### 3.1 批量排课接口

**接口路径**：`POST /api/education/course/batch-schedule`

**权限要求**：`education:course:schedule`

**请求示例**：
```json
{
  "courseIds": [1, 2, 3],
  "startDate": "2026-11-17",
  "weekCount": 4,
  "checkConflict": true
}
```

**响应示例**：
```json
{
  "code": 200,
  "msg": "批量排课完成",
  "data": {
    "successCount": 12,
    "failCount": 2,
    "totalSchedules": 14,
    "conflictLessons": [
      {
        "courseId": 1,
        "courseName": "优言绘本共读(Elephant and Piggie)",
        "scheduleId": 5,
        "conflictTime": "2026-11-18 19:00:00",
        "conflictReason": "该时间段已存在课程",
        "teacherName": "Mae"
      }
    ],
    "createdLessons": [
      {
        "lessonId": 101,
        "courseName": "优言绘本共读(Elephant and Piggie)",
        "teacherName": "Mae",
        "startTime": "2026-11-17 19:00:00",
        "lessonName": "Elephant and Piggie - 第1次课"
      }
    ]
  }
}
```

## 4. 核心算法设计

### 4.1 时间计算算法

```java
/**
 * 根据周课表和起始周一，计算实际上课时间
 * 
 * @param startMonday 起始周一日期
 * @param schedule 周课表
 * @param weekOffset 周偏移量（0表示第一周）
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
```

### 4.2 冲突检测算法

检测以下三种冲突：

**1. 重复排课检测**
```java
/**
 * 检测该时间点是否已存在课程
 */
private boolean isDuplicateLesson(Long courseId, Long teacherId, LocalDateTime startTime) {
    LambdaQueryWrapper<LessonDO> wrapper = Wrappers.lambdaQuery(LessonDO.class)
        .eq(LessonDO::getCourseId, courseId)
        .eq(LessonDO::getTeacherId, teacherId)
        .eq(LessonDO::getStartTime, startTime)
        .ne(LessonDO::getStatus, RecordStatusEnum.DISABLED.getValue());
    
    return lessonMapper.selectCount(wrapper) > 0;
}
```

**2. 教师时间冲突检测**
```java
/**
 * 检测教师在该时间段是否有其他课程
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
```

**3. 班级时间冲突检测**
```java
/**
 * 检测班级在该时间段是否有其他课程
 */
private boolean isCourseConflict(Long courseId, LocalDateTime startTime, Long duration) {
    // 逻辑同教师冲突检测，只是条件改为 course_id
    // ...
}
```

### 4.3 批量生成流程

```java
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
        CourseDO course = courseMapper.selectById(courseId);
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
        int currentSequence = lastSequence + 1; // 从最后一个序号+1开始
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
            
            // 3.6 检测冲突（可选）
            if (Boolean.TRUE.equals(req.getCheckConflict())) {
                ConflictInfo conflict = checkConflict(course, schedule, lessonStartTime);
                if (conflict != null) {
                    resp.getConflictLessons().add(conflict);
                    failCount++;
                    continue; // 跳过有冲突的课程，但序号不递增
                }
            }
            
            // 3.7 构建课程请求（使用当前序号）
            LessonReq lessonReq = buildLessonReq(course, schedule, lessonStartTime, currentSequence);
            
            // 3.8 创建课程
            try {
                Long lessonId = lessonService.create(lessonReq);
                successCount++;
                currentSequence++; // 创建成功后序号递增
                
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
                log.error("课程创建失败，班级：{}，时间：{}，错误：{}", 
                    course.getName(), lessonStartTime, e.getMessage(), e);
                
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
```

### 4.4 辅助类和方法

```java
/**
 * 待排课程信息（用于排序）
 */
@Data
@AllArgsConstructor
private static class ScheduledLesson {
    private CourseScheduleDO schedule;
    private LocalDateTime startTime;
}

/**
 * 从课节名称中提取序号
 * 例如："优言绘本共读(Elephant and Piggie) - 40" → 40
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
 */
private Integer getLastLessonSequence(Long courseId) {
    LambdaQueryWrapper<LessonDO> wrapper = Wrappers.lambdaQuery(LessonDO.class)
        .eq(LessonDO::getCourseId, courseId)
        .ne(LessonDO::getStatus, RecordStatusEnum.DISABLED.getValue())
        .orderByDesc(LessonDO::getId)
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
    return 0; // 返回0，这样 +1 后就是从1开始
}

/**
 * 查询班级的所有启用的周课表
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
 * 检测冲突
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
    
    return null; // 无冲突
}

/**
 * 构建课程请求对象
 * 
 * @param course 班级信息
 * @param schedule 周课表
 * @param startTime 开始时间
 * @param lessonSequence 课节序号（全局递增）
 */
private LessonReq buildLessonReq(CourseDO course, CourseScheduleDO schedule, 
                                  LocalDateTime startTime, int lessonSequence) {
    LessonReq lessonReq = new LessonReq();
    lessonReq.setCourseId(course.getId());
    lessonReq.setCourseUid(course.getCourseUid());
    lessonReq.setTeacherId(schedule.getTeacherId());
    lessonReq.setStartTime(startTime);
    lessonReq.setDuration(schedule.getDurationMinutes().longValue());
    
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
```

## 5. 数据库优化

### 5.1 添加索引

为冲突检测优化查询性能：

```sql
-- 添加复合索引用于冲突检测
ALTER TABLE edu_lesson 
ADD INDEX idx_conflict_check (course_id, teacher_id, start_time, status);

-- 添加教师时间范围查询索引
ALTER TABLE edu_lesson 
ADD INDEX idx_teacher_time (teacher_id, start_time, status);
```

## 6. 前端设计

### 6.1 触发入口

在班级管理列表页，在"新增"按钮旁边添加"批量排课"按钮：

```vue
<a-button type="primary" @click="openBatchScheduleModal">
  <template #icon><CalendarOutlined /></template>
  批量排课
</a-button>
```

### 6.2 批量排课对话框

**BatchScheduleModal.vue**

```vue
<template>
  <a-modal
    v-model:visible="visible"
    title="按「周课表」进行批量排课"
    width="600px"
    :confirm-loading="loading"
    @ok="handleSubmit"
  >
    <!-- 温馨提醒 -->
    <a-alert type="warning" show-icon style="margin-bottom: 20px">
      <template #message>
        <div>1. 此功能适合按周排课的机构，并且有大量固定时间预约的学生</div>
        <div>2. 排课前请先点击 
          <a @click="openScheduleTemplate">周课表模板</a> 编辑好模板再排课
        </div>
      </template>
    </a-alert>
    
    <!-- 表单 -->
    <a-form ref="formRef" :model="formData" :label-col="{ span: 6 }">
      <!-- 选择班级 -->
      <a-form-item 
        label="选择班级" 
        name="courseIds"
        :rules="[{ required: true, message: '请选择班级' }]"
      >
        <a-select
          v-model:value="formData.courseIds"
          mode="multiple"
          placeholder="请选择要排课的班级（可多选）"
          :options="courseOptions"
          :field-names="{ label: 'name', value: 'id' }"
          allow-search
          allow-clear
        />
      </a-form-item>
      
      <!-- 开课日期 -->
      <a-form-item 
        label="开课日期" 
        name="startDate"
        :rules="[
          { required: true, message: '请选择开课日期' },
          { validator: validateMonday }
        ]"
      >
        <a-date-picker
          v-model:value="formData.startDate"
          placeholder="选择开始上课日期，请选择某周的周一"
          style="width: 100%"
          :disabled-date="disabledDate"
          format="YYYY-MM-DD"
        />
      </a-form-item>
      
      <!-- 循环周数 -->
      <a-form-item 
        label="循环周数" 
        name="weekCount"
        :rules="[{ required: true, message: '请输入循环周数' }]"
      >
        <a-input-number
          v-model:value="formData.weekCount"
          :min="1"
          :max="52"
          placeholder="请输入循环周数"
          style="width: 100%"
        />
      </a-form-item>
      
      <!-- 检查冲突 -->
      <a-form-item label="检查冲突" name="checkConflict">
        <a-switch v-model:checked="formData.checkConflict" />
        <span style="margin-left: 8px; color: #999">
          开启后，发现冲突将跳过该课程
        </span>
      </a-form-item>
    </a-form>
    
    <!-- 进度显示 -->
    <div v-if="progress.show" style="margin-top: 20px">
      <a-spin :spinning="loading">
        <div>正在排课中... {{ progress.current }}/{{ progress.total }}</div>
        <a-progress 
          :percent="progress.percent" 
          status="active"
        />
      </a-spin>
    </div>
  </a-modal>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { message } from 'ant-design-vue'
import { listCourses } from '@/api/course'
import { batchScheduleLessons } from '@/api/course'
import dayjs from 'dayjs'

const visible = ref(false)
const loading = ref(false)
const formRef = ref()
const courseOptions = ref([])

const formData = reactive({
  courseIds: [],
  startDate: null,
  weekCount: 1,
  checkConflict: true
})

const progress = reactive({
  show: false,
  current: 0,
  total: 0,
  percent: 0
})

// 打开对话框
const open = async () => {
  visible.value = true
  await loadCourseOptions()
}

// 加载班级选项
const loadCourseOptions = async () => {
  const res = await listCourses()
  courseOptions.value = res.data || []
}

// 验证是否为周一
const validateMonday = (rule, value) => {
  if (!value) return Promise.resolve()
  
  const dayOfWeek = dayjs(value).day()
  if (dayOfWeek !== 1) {
    return Promise.reject('请选择周一作为开课日期')
  }
  return Promise.resolve()
}

// 禁用过去的日期
const disabledDate = (current) => {
  return current && current < dayjs().startOf('day')
}

// 提交
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    
    loading.value = true
    progress.show = true
    progress.current = 0
    progress.total = 100
    progress.percent = 0
    
    const params = {
      courseIds: formData.courseIds,
      startDate: dayjs(formData.startDate).format('YYYY-MM-DD'),
      weekCount: formData.weekCount,
      checkConflict: formData.checkConflict
    }
    
    const res = await batchScheduleLessons(params)
    
    // 显示结果
    if (res.data.failCount > 0) {
      showResult(res.data)
    } else {
      message.success(`批量排课成功，共创建 ${res.data.successCount} 个课程`)
      visible.value = false
      emit('success')
    }
  } catch (error) {
    console.error('批量排课失败', error)
  } finally {
    loading.value = false
    progress.show = false
  }
}

// 显示结果对话框
const showResult = (result) => {
  Modal.info({
    title: '批量排课完成',
    width: 700,
    content: h('div', [
      h('div', { style: 'margin-bottom: 16px' }, [
        h('span', { style: 'color: #52c41a; font-size: 16px' }, 
          `✅ 成功创建：${result.successCount} 个课程`),
        h('br'),
        h('span', { style: 'color: #ff4d4f; font-size: 16px' }, 
          `❌ 失败/冲突：${result.failCount} 个课程`)
      ]),
      
      result.conflictLessons && result.conflictLessons.length > 0 && 
        h('div', [
          h('div', { style: 'font-weight: bold; margin-bottom: 8px' }, '【冲突详情】'),
          ...result.conflictLessons.map(conflict => 
            h('div', { style: 'color: #999; margin-left: 16px' }, 
              `- ${conflict.courseName} - ${conflict.conflictTime} - ${conflict.conflictReason}`)
          )
        ])
    ]),
    okText: '关闭',
    onOk: () => {
      visible.value = false
      emit('success')
    }
  })
}

defineExpose({ open })
</script>
```

### 6.3 API 调用

**api/course.js**

```javascript
import request from '@/utils/request'

/**
 * 批量排课
 */
export function batchScheduleLessons(data) {
  return request({
    url: '/api/education/course/batch-schedule',
    method: 'post',
    data
  })
}
```

## 7. 性能优化

### 7.1 批量查询优化

```java
// 一次性查询所有班级信息，避免循环查询
Map<Long, CourseDO> courseMap = courseMapper.selectBatchIds(req.getCourseIds())
    .stream()
    .collect(Collectors.toMap(CourseDO::getId, c -> c));

// 一次性查询所有班级的周课表
List<CourseScheduleDO> allSchedules = courseScheduleMapper.selectList(
    Wrappers.lambdaQuery(CourseScheduleDO.class)
        .in(CourseScheduleDO::getCourseId, req.getCourseIds())
        .eq(CourseScheduleDO::getStatus, 1)
);

// 按班级ID分组
Map<Long, List<CourseScheduleDO>> scheduleMap = allSchedules.stream()
    .collect(Collectors.groupingBy(CourseScheduleDO::getCourseId));
```

### 7.2 并发控制

对于大批量排课（超过50个课程），使用线程池控制并发：

```java
// 使用 CompletableFuture 并发创建课程
ExecutorService executor = Executors.newFixedThreadPool(5); // 限制5个并发

List<CompletableFuture<LessonSummary>> futures = new ArrayList<>();

for (...) {
    CompletableFuture<LessonSummary> future = CompletableFuture.supplyAsync(() -> {
        try {
            Long lessonId = lessonService.create(lessonReq);
            return buildLessonSummary(lessonId, course, schedule, lessonStartTime);
        } catch (Exception e) {
            log.error("课程创建失败", e);
            return null;
        }
    }, executor);
    
    futures.add(future);
}

// 等待所有任务完成
CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

executor.shutdown();
```

### 7.3 ClassIn API 限流处理

```java
// 添加重试机制和延迟
@Retryable(
    value = {ClassinApiException.class},
    maxAttempts = 3,
    backoff = @Backoff(delay = 1000, multiplier = 2)
)
public Long createWithRetry(LessonReq req) {
    try {
        return lessonService.create(req);
    } catch (Exception e) {
        // 如果是限流错误，等待后重试
        if (e.getMessage().contains("rate limit")) {
            Thread.sleep(2000);
            throw new ClassinApiException("ClassIn API 限流，正在重试");
        }
        throw e;
    }
}
```

## 8. 安全性设计

### 8.1 权限控制

```java
@SaCheckPermission("education:course:schedule")
@PostMapping("/batch-schedule")
public R<BatchScheduleResp> batchSchedule(@RequestBody @Valid BatchScheduleReq req) {
    // 验证用户是否有权限操作这些班级
    String currentAgentCode = StpUtil.getExtra("agentCode").toString();
    for (Long courseId : req.getCourseIds()) {
        CourseDO course = courseService.getById(courseId);
        if (course == null || !currentAgentCode.equals(course.getAgentCode())) {
            throw new BusinessException("无权限操作该班级");
        }
    }
    
    return R.ok(courseService.batchScheduleLessons(req));
}
```

### 8.2 操作日志

```java
@OperationLog(title = "批量排课", operateType = OperateType.INSERT)
public BatchScheduleResp batchScheduleLessons(BatchScheduleReq req) {
    // ... 实现逻辑
}
```

### 8.3 数据隔离

所有创建的课程自动继承班级的 `agent_code`，确保数据隔离。

## 9. 测试计划

### 9.1 单元测试

```java
@Test
public void testCalculateLessonDateTime() {
    LocalDate startMonday = LocalDate.of(2026, 11, 17); // 周一
    CourseScheduleDO schedule = new CourseScheduleDO();
    schedule.setWeekDay(3); // 周三
    schedule.setStartTime(LocalTime.of(19, 0));
    
    LocalDateTime result = service.calculateLessonDateTime(startMonday, schedule, 0);
    
    assertEquals(LocalDate.of(2026, 11, 19), result.toLocalDate());
    assertEquals(LocalTime.of(19, 0), result.toLocalTime());
}

@Test
public void testConflictDetection() {
    // 创建已存在的课程
    LessonDO existingLesson = createTestLesson();
    lessonMapper.insert(existingLesson);
    
    // 检测冲突
    boolean conflict = service.isDuplicateLesson(
        existingLesson.getCourseId(),
        existingLesson.getTeacherId(),
        existingLesson.getStartTime()
    );
    
    assertTrue(conflict);
}
```

### 9.2 集成测试

```java
@Test
@Transactional
public void testBatchSchedule() {
    BatchScheduleReq req = new BatchScheduleReq();
    req.setCourseIds(Arrays.asList(1L, 2L));
    req.setStartDate(LocalDate.of(2026, 11, 17));
    req.setWeekCount(2);
    req.setCheckConflict(true);
    
    BatchScheduleResp resp = courseService.batchScheduleLessons(req);
    
    assertNotNull(resp);
    assertTrue(resp.getSuccessCount() > 0);
}
```

### 9.3 场景测试

| 场景 | 测试内容 | 预期结果 |
|------|---------|---------|
| 正常排课 | 选择1个班级，4周 | 成功创建所有课程 |
| 多班级排课 | 选择3个班级，2周 | 成功创建所有班级的课程 |
| 冲突检测 | 在已有课程的时间段排课 | 检测到冲突，跳过该课程 |
| 教师冲突 | 同一教师在相同时间有多个班级 | 检测到教师冲突 |
| 无周课表 | 班级没有配置周课表 | 跳过该班级，提示警告 |
| ClassIn失败 | ClassIn API 调用失败 | 记录失败信息，继续处理其他课程 |
| 日期验证 | 选择非周一日期 | 前端和后端都提示错误 |

## 10. 实施计划

### 10.1 开发任务

**后端开发**（预计 3 天）：
1. Day 1: 创建请求/响应模型，实现时间计算和冲突检测算法
2. Day 2: 实现批量排课核心逻辑，添加 API 接口
3. Day 3: 编写单元测试和集成测试，优化性能

**前端开发**（预计 2 天）：
1. Day 1: 创建批量排课对话框组件，实现表单验证
2. Day 2: 集成 API 调用，添加进度显示和结果展示

**联调测试**（预计 1 天）：
1. 功能测试、边界测试、性能测试

**总计**：6 个工作日

### 10.2 上线清单

- [ ] 后端代码开发完成
- [ ] 前端代码开发完成
- [ ] 单元测试通过
- [ ] 集成测试通过
- [ ] 数据库索引已添加
- [ ] API 权限配置完成
- [ ] 操作日志配置完成
- [ ] 测试环境验证通过
- [ ] 性能测试通过
- [ ] 用户手册更新
- [ ] 代码审查通过

## 11. 风险评估

| 风险 | 影响 | 概率 | 应对措施 |
|------|------|------|---------|
| ClassIn API 限流 | 高 | 中 | 添加重试机制和限流控制 |
| 大批量排课超时 | 中 | 中 | 使用异步任务处理 |
| 时间计算错误 | 高 | 低 | 充分的单元测试覆盖 |
| 并发冲突 | 中 | 低 | 使用数据库锁或乐观锁 |
| 教师账号不存在 | 中 | 低 | 自动创建 ClassIn 账号 |

## 12. 后续优化

1. **异步任务支持**：对于超过100个课程的排课，使用异步任务处理
2. **排课预览**：在确认前预览将要创建的课程列表
3. **批量修改**：支持批量修改已排课程
4. **排课模板**：保存常用的排课配置为模板
5. **智能排课**：根据教师空闲时间自动推荐排课方案
6. **排课日历视图**：可视化展示排课结果

---

## 附录

### A. 状态码说明

| 状态码 | 说明 |
|-------|------|
| 200 | 成功 |
| 400 | 参数错误（如日期不是周一） |
| 403 | 权限不足 |
| 404 | 班级或周课表不存在 |
| 500 | 服务器内部错误 |

### B. 错误信息

| 错误码 | 错误信息 | 说明 |
|-------|---------|------|
| E001 | 开始日期必须是周一 | 起始日期验证失败 |
| E002 | 班级不存在 | 班级ID无效 |
| E003 | 班级没有配置周课表模板 | 该班级未设置周课表 |
| E004 | 该时间段已存在课程 | 重复排课 |
| E005 | 教师时间冲突 | 教师在该时间有其他课程 |
| E006 | ClassIn API 调用失败 | 第三方API错误 |

### C. 相关表结构

- `edu_course` - 班级表
- `edu_course_schedule` - 周课表模板
- `edu_lesson` - 实际课程
- `edu_teacher` - 教师表
- `classin_user` - ClassIn 用户映射表
