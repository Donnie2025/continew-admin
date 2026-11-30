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

package top.continew.admin.education.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import top.continew.admin.common.model.entity.BaseDO;

import java.io.Serial;
import java.time.LocalTime;

/**
 * 课程固定时间实体
 *
 * @author don
 * @since 2026/11/10
 */
@Data
@TableName("edu_course_schedule")
public class CourseScheduleDO extends BaseDO {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 课程名称（冗余字段）
     */
    private String courseName;

    /**
     * 授课教师ID
     */
    private Long teacherId;

    /**
     * 授课教师姓名（冗余字段）
     */
    private String teacherName;

    /**
     * 星期几（1-周一, 2-周二, 3-周三, 4-周四, 5-周五, 6-周六, 7-周日）
     */
    private Integer weekDay;

    /**
     * 上课时间（格式：HH:mm:ss）
     */
    private LocalTime startTime;

    /**
     * 课程时长（分钟）
     */
    private Integer durationMinutes;

    /**
     * 是否录课（0：不录课；1：录课）
     */
    private Integer enableRecording;

    /**
     * 台上人数（People on Stage）
     */
    private Integer onStage;

    /**
     * 备注说明
     */
    private String remark;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 状态（0：已删除；1：启用；2：禁用）
     */
    private Integer status;
}
