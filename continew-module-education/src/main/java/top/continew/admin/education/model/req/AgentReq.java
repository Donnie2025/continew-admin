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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;
import org.hibernate.validator.constraints.Length;

import java.io.Serial;
import java.io.Serializable;

/**
 * 创建或修改代理商参数
 *
 * @author don
 * @since 2026/11/25
 */
@Data
@Schema(description = "创建或修改代理商参数")
public class AgentReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 机构编码（全表唯一）
     */
    @Schema(description = "机构编码", example = "AGENT001")
    @NotBlank(message = "机构编码不能为空")
    @Length(max = 50, message = "机构编码长度不能超过 {max} 个字符")
    private String code;

    /**
     * 机构名称
     */
    @Schema(description = "机构名称", example = "北京分校")
    @NotBlank(message = "机构名称不能为空")
    @Length(max = 100, message = "机构名称长度不能超过 {max} 个字符")
    private String name;

    /**
     * 别名（内部系统标识）
     */
    @Schema(description = "别名", example = "Beijing")
    @NotBlank(message = "别名不能为空")
    @Length(max = 50, message = "别名长度不能超过 {max} 个字符")
    private String alias;

    /**
     * 邀请码
     */
    @Schema(description = "邀请码", example = "INV123")
    @Length(max = 50, message = "邀请码长度不能超过 {max} 个字符")
    private String inviteCode;

    /**
     * 备注
     */
    @Schema(description = "备注")
    @Length(max = 500, message = "备注长度不能超过 {max} 个字符")
    private String remark;

    /**
     * 状态（1：启用；2：禁用）
     */
    @Schema(description = "状态（1：启用；2：禁用）", example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;
}
