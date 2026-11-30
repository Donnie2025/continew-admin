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

package top.continew.admin.education.model.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 检查排课响应
 *
 * @author don
 * @since 2025/01/17
 */
@Data
@Schema(description = "检查排课响应")
public class CheckScheduleResp implements Serializable {

    @Schema(description = "总课节数")
    private Integer totalLessons;

    @Schema(description = "已排课数量")
    private Integer scheduledCount;

    @Schema(description = "未排课数量")
    private Integer unscheduledCount;

    @Schema(description = "课节明细列表")
    private List<LessonCheckItem> lessons;

    /**
     * 课节检查项
     */
    @Data
    @Schema(description = "课节检查项")
    public static class LessonCheckItem implements Serializable {

        @Schema(description = "班级名称")
        private String courseName;

        @Schema(description = "上课时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
        private LocalDateTime startTime;

        @Schema(description = "是否已排课")
        private Boolean isScheduled;

        @Schema(description = "课节名称（如已排课）")
        private String lessonName;

        @Schema(description = "教师名称")
        private String teacherName;
    }
}
