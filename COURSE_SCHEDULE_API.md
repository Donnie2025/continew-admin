# 班级固定课时间管理 API 文档

## 概述

为班级管理模块新增了固定课时间设置功能，支持为每个班级配置固定的上课时间（如每周一 19:00）。

## 数据库表

### edu_course_schedule 表结构

```sql
CREATE TABLE `edu_course_schedule` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `course_id` bigint(20) NOT NULL COMMENT '课程ID，关联edu_course表',
  `course_name` varchar(100) DEFAULT NULL COMMENT '课程名称（冗余字段）',
  `teacher_id` bigint(20) DEFAULT NULL COMMENT '授课教师ID，关联edu_teacher表',
  `teacher_name` varchar(50) DEFAULT NULL COMMENT '授课教师姓名（冗余字段）',
  `week_day` tinyint(1) NOT NULL COMMENT '星期几（1-周一, 2-周二, 3-周三, 4-周四, 5-周五, 6-周六, 7-周日）',
  `start_time` time NOT NULL COMMENT '上课时间（格式：HH:mm:ss，例如：13:30:00）',
  `duration_minutes` int NOT NULL DEFAULT 60 COMMENT '课程时长（分钟）',
  `enable_recording` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否录课（0：不录课；1：录课）',
  `on_stage` int DEFAULT NULL COMMENT '台上人数（People on Stage）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  `sort` int NOT NULL DEFAULT 999 COMMENT '排序',
  `status` tinyint(1) UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态（0：已删除；1：启用；2：禁用）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_user` bigint(20) NOT NULL COMMENT '创建人',
  `update_user` bigint(20) DEFAULT NULL COMMENT '修改人',
  PRIMARY KEY (`id`),
  KEY `idx_course_id` (`course_id`),
  KEY `idx_teacher_id` (`teacher_id`),
  KEY `idx_week_day` (`week_day`),
  KEY `idx_status` (`status`),
  KEY `idx_course_weekday` (`course_id`, `week_day`, `status`),
  CONSTRAINT `fk_course_schedule_course` FOREIGN KEY (`course_id`) REFERENCES `edu_course` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_course_schedule_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `edu_teacher` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程固定时间表';
```

## API 接口

### 1. 获取班级的固定课时间列表

**接口地址：** `GET /api/education/course/schedule/{courseId}`

**请求参数：**
- `courseId` (路径参数): 班级ID

**响应示例：**
```json
[
  {
    "id": 1,
    "courseId": 10,
    "teacherId": 5,
    "teacherName": "Mae",
    "weekDay": 1,
    "startTime": "19:00:00",
    "durationMinutes": 60,
    "enableRecording": 0,
    "onStage": 6,
    "remark": "周一晚上课程"
  },
  {
    "id": 2,
    "courseId": 10,
    "teacherId": 5,
    "teacherName": "Mae",
    "weekDay": 3,
    "startTime": "19:30:00",
    "durationMinutes": 60,
    "enableRecording": 1,
    "onStage": 6,
    "remark": "周三晚上课程"
  }
]
```

### 2. 获取固定课时间详情

**接口地址：** `GET /api/education/course/schedule/detail/{id}`

**请求参数：**
- `id` (路径参数): 固定时间ID

**响应示例：**
```json
{
  "id": 1,
  "courseId": 10,
  "teacherId": 5,
  "teacherName": "Mae",
  "weekDay": 1,
  "startTime": "19:00:00",
  "durationMinutes": 60,
  "enableRecording": 0,
  "onStage": 6,
  "remark": "周一晚上课程"
}
```

### 3. 创建固定课时间

**接口地址：** `POST /api/education/course/schedule`

**请求体示例：**
```json
{
  "courseId": 10,
  "teacherId": 5,
  "weekDay": 1,
  "startTime": "19:00:00",
  "durationMinutes": 60,
  "enableRecording": 0,
  "onStage": 6,
  "remark": "周一晚上课程"
}
```

**字段说明：**
- `courseId` (必填): 课程ID
- `teacherId` (必填): 授课教师ID
- `weekDay` (必填): 星期几（1-7，1表示周一，7表示周日）
- `startTime` (必填): 上课时间（格式：HH:mm:ss）
- `durationMinutes` (必填): 课程时长（分钟）
- `enableRecording` (可选): 是否录课（0：不录课；1：录课），默认为0
- `onStage` (可选): 台上人数
- `remark` (可选): 备注说明

**响应：**
```json
1
```
返回创建的固定时间ID

### 4. 更新固定课时间

**接口地址：** `PUT /api/education/course/schedule/{id}`

**请求参数：**
- `id` (路径参数): 固定时间ID

**请求体示例：**
```json
{
  "courseId": 10,
  "teacherId": 5,
  "weekDay": 2,
  "startTime": "20:00:00",
  "durationMinutes": 90,
  "enableRecording": 1,
  "onStage": 8,
  "remark": "周二晚上课程（已修改）"
}
```

### 5. 删除固定课时间

**接口地址：** `DELETE /api/education/course/schedule/{id}`

**请求参数：**
- `id` (路径参数): 固定时间ID

**说明：** 软删除，将 status 设置为 0

### 6. 批量删除固定课时间

**接口地址：** `DELETE /api/education/course/schedule/batch`

**请求体示例：**
```json
[1, 2, 3]
```

## 代码结构

### 后端文件

1. **实体类**
   - `CourseScheduleDO.java` - 课程固定时间实体

2. **请求/响应类**
   - `CourseScheduleReq.java` - 固定时间请求参数（新增）
   - `CourseScheduleResp.java` - 固定时间响应信息

3. **Mapper**
   - `CourseScheduleMapper.java` - MyBatis-Plus Mapper接口

4. **Service**
   - `CourseScheduleService.java` - 服务接口（新增）
   - `CourseScheduleServiceImpl.java` - 服务实现（新增）

5. **Controller**
   - `CourseController.java` - 在现有控制器中新增固定时间管理接口

### 主要功能

1. **自动填充冗余字段**
   - 创建/更新时自动填充 `courseName` 和 `teacherName`
   - 方便查询和展示，避免关联查询

2. **数据验证**
   - `weekDay` 必须在 1-7 之间
   - `durationMinutes` 必须大于 0
   - `courseId` 和 `teacherId` 必须存在

3. **软删除机制**
   - 删除时只将 `status` 设置为 0，不物理删除
   - 查询时自动过滤已删除记录（status=0）

4. **排序规则**
   - 按星期几升序
   - 同一天按上课时间升序
   - 相同时间按 sort 字段升序

## 使用示例

### 前端调用示例

```javascript
import { request } from '@/utils/request'

// 获取班级的固定时间列表
export function getCourseSchedules(courseId) {
  return request({
    url: `/education/course/schedule/${courseId}`,
    method: 'get'
  })
}

// 创建固定时间
export function createCourseSchedule(data) {
  return request({
    url: '/education/course/schedule',
    method: 'post',
    data
  })
}

// 更新固定时间
export function updateCourseSchedule(id, data) {
  return request({
    url: `/education/course/schedule/${id}`,
    method: 'put',
    data
  })
}

// 删除固定时间
export function deleteCourseSchedule(id) {
  return request({
    url: `/education/course/schedule/${id}`,
    method: 'delete'
  })
}
```

### 业务场景

1. **查看班级上课时间**
   - 在班级详情页展示该班级的所有固定上课时间
   - 按星期几分组显示，如"周一 19:00"、"周三 19:30"

2. **添加固定时间**
   - 班级管理员可以为班级添加多个固定上课时间
   - 支持设置教师、时长、是否录课等属性

3. **修改上课时间**
   - 当班级时间调整时，可以修改固定时间配置
   - 教师变更时更新教师信息

4. **删除过期时间**
   - 当某个时间段不再使用时，可以删除该配置
   - 支持批量删除多个时间配置

## 注意事项

1. **外键约束**
   - 删除课程时，相关固定时间会级联删除（ON DELETE CASCADE）
   - 删除教师时，相关固定时间的 teacher_id 会设置为 NULL（ON DELETE SET NULL）

2. **数据一致性**
   - 所有创建和更新操作使用 `@Transactional` 确保事务一致性
   - 自动填充冗余字段避免数据不一致

3. **性能优化**
   - 建立了复合索引 `idx_course_weekday` 优化查询性能
   - 查询时只获取启用状态（status=1）的记录

4. **时间格式**
   - `startTime` 使用 `LocalTime` 类型，格式为 HH:mm:ss
   - 前端传递时需要使用完整格式，如 "19:00:00" 而不是 "19:00"

5. **星期几编码**
   - 1-周一，2-周二，3-周三，4-周四，5-周五，6-周六，7-周日
   - 与 ISO 8601 标准一致
