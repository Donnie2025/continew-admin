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

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 冲突信息
 *
 * @author don
 * @since 2026/11/17
 */
@Data
@Schema(description = "冲突信息")
public class ConflictInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 班级ID
     */
    @Schema(description = "班级ID")
    private Long courseId;

    /**
     * 班级名称
     */
    @Schema(description = "班级名称")
    private String courseName;

    /**
     * 周课表ID
     */
    @Schema(description = "周课表ID")
    private Long scheduleId;

    /**
     * 冲突时间
     */
    @Schema(description = "冲突时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime conflictTime;

    /**
     * 冲突原因
     */
    @Schema(description = "冲突原因")
    private String conflictReason;

    /**
     * 教师名称
     */
    @Schema(description = "教师名称")
    private String teacherName;
}
