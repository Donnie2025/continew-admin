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

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量排课响应
 *
 * @author don
 * @since 2026/11/17
 */
@Data
@Schema(description = "批量排课响应")
public class BatchScheduleResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 成功创建的课程数量
     */
    @Schema(description = "成功创建的课程数量")
    private Integer successCount;

    /**
     * 失败数量
     */
    @Schema(description = "失败数量")
    private Integer failCount;

    /**
     * 总共需要创建的课程数
     */
    @Schema(description = "总共需要创建的课程数")
    private Integer totalSchedules;

    /**
     * 冲突课程列表
     */
    @Schema(description = "冲突课程列表")
    private List<ConflictInfo> conflictLessons;

    /**
     * 成功创建的课程摘要
     */
    @Schema(description = "成功创建的课程摘要")
    private List<LessonSummary> createdLessons;
}
