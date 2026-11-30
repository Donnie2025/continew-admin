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

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 批量排课请求
 *
 * @author don
 * @since 2026/11/17
 */
@Data
@Schema(description = "批量排课请求")
public class BatchScheduleReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 班级ID列表
     */
    @Schema(description = "班级ID列表", example = "[1, 2, 3]")
    @NotEmpty(message = "班级ID列表不能为空")
    private List<Long> courseIds;

    /**
     * 排课开始日期（必须是周一）
     */
    @Schema(description = "排课开始日期（必须是周一）", example = "2026-11-17")
    @NotNull(message = "开始日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /**
     * 循环周数
     */
    @Schema(description = "循环周数", example = "4")
    @NotNull(message = "循环周数不能为空")
    @Min(value = 1, message = "循环周数至少为1周")
    @Max(value = 52, message = "循环周数不能超过52周")
    private Integer weekCount;

    /**
     * 是否检查冲突
     */
    @Schema(description = "是否检查冲突", example = "true")
    private Boolean checkConflict = true;
}
