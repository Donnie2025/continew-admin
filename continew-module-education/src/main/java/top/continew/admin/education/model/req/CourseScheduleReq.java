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

package top.continew.admin.education.model.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;

/**
 * 课程固定时间请求信息
 *
 * @author don
 * @since 2026/11/10
 */
@Data
@Schema(description = "课程固定时间请求信息")
public class CourseScheduleReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课程ID
     */
    @Schema(description = "课程ID", example = "1")
    @NotNull(message = "课程ID不能为空")
    private Long courseId;

    /**
     * 授课教师ID
     */
    @Schema(description = "授课教师ID", example = "10")
    @NotNull(message = "授课教师ID不能为空")
    private Long teacherId;

    /**
     * 星期几（1-周一, 2-周二, 3-周三, 4-周四, 5-周五, 6-周六, 7-周日）
     */
    @Schema(description = "星期几（1-周一, 2-周二, 3-周三, 4-周四, 5-周五, 6-周六, 7-周日）", example = "1")
    @NotNull(message = "星期几不能为空")
    @Min(value = 1, message = "星期几必须在1-7之间")
    @Max(value = 7, message = "星期几必须在1-7之间")
    private Integer weekDay;

    /**
     * 上课时间（格式：HH:mm:ss）
     */
    @Schema(description = "上课时间", example = "13:30:00")
    @NotNull(message = "上课时间不能为空")
    private LocalTime startTime;

    /**
     * 课程时长（分钟）
     */
    @Schema(description = "课程时长（分钟）", example = "60")
    @NotNull(message = "课程时长不能为空")
    @Min(value = 1, message = "课程时长必须大于0")
    private Integer durationMinutes;

    /**
     * 是否录课（0：不录课；1：录课）
     */
    @Schema(description = "是否录课（0：不录课；1：录课）", example = "0")
    private Integer enableRecording;

    /**
     * 台上人数
     */
    @Schema(description = "台上人数", example = "6")
    private Integer onStage;

    /**
     * 备注说明
     */
    @Schema(description = "备注说明", example = "周一下午课程")
    private String remark;
}
