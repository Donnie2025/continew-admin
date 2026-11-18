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

import jakarta.validation.constraints.*;

import lombok.Data;

import io.swagger.v3.oas.annotations.media.Schema;

import org.hibernate.validator.constraints.Length;

import java.io.Serial;
import java.io.Serializable;
import java.time.*;

/**
 * 创建或修改教师参数
 *
 * @author donnie
 * @since 2025/04/04 18:33
 */
@Data
@Schema(description = "创建或修改教师参数")
public class TeacherReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 教师姓名
     */
    @Schema(description = "教师姓名")
    @NotBlank(message = "教师姓名不能为空")
    @Length(max = 50, message = "教师姓名长度不能超过 {max} 个字符")
    private String name;

    /**
     * 评分
     */
    @Schema(description = "评分")
    @NotNull(message = "评分不能为空")
    private Integer score;

    /**
     * 单价
     */
    @Schema(description = "单价")
    @NotNull(message = "单价不能为空")
    private Integer rate;

    /**
     * 性别（male-男 female-女）
     */
    @Schema(description = "性别（male-男 female-女）")
    private String gender;

    /**
     * 是否展示
     */
    @Schema(description = "是否展示")
    @NotNull(message = "是否展示不能为空")
    private Integer isShow;

    /**
     * 是否固定
     */
    @Schema(description = "是否固定")
    @NotNull(message = "是否固定不能为空")
    private Integer isFixed;

    /**
     * 手机号码
     */
    @Schema(description = "手机号码")
    @Length(max = 20, message = "手机号码长度不能超过 {max} 个字符")
    private String phone;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    @Length(max = 100, message = "邮箱长度不能超过 {max} 个字符")
    private String email;

    /**
     * 头像地址
     */
    @Schema(description = "头像地址")
    @Length(max = 512, message = "头像地址长度不能超过 {max} 个字符")
    private String avatar;

    /**
     * 音频地址
     */
    @Schema(description = "音频地址")
    @Length(max = 512, message = "音频地址长度不能超过 {max} 个字符")
    private String audioUrl;

    /**
     * 视频地址
     */
    @Schema(description = "视频地址")
    @Length(max = 512, message = "视频地址长度不能超过 {max} 个字符")
    private String videoUrl;

    /**
     * 简介
     */
    @Schema(description = "简介")
    @Length(max = 256, message = "简介长度不能超过 {max} 个字符")
    private String briefIntro;

    /**
     * 描述
     */
    @Schema(description = "描述")
    @Length(max = 1024, message = "描述长度不能超过 {max} 个字符")
    private String description;

    /**
     * 所属组
     */
    @Schema(description = "所属组")
    @Length(max = 100, message = "所属组长度不能超过 {max} 个字符")
    private String groupName;

    /**
     * 教学能力标签（Hao-1对1, Group-1对多, ClassIn-ClassIn教室，逗号分隔）
     */
    @Schema(description = "教学能力标签", example = "Hao,Group")
    @Length(max = 256, message = "教学能力标签长度不能超过 {max} 个字符")
    private String capability;

    /**
     * 是否在教师端展示工资（0：不展示；1：展示）
     */
    @Schema(description = "是否在教师端展示工资（0：不展示；1：展示）")
    private Integer showSalary;

    /**
     * 排序
     */
    @Schema(description = "排序")
    @NotNull(message = "排序不能为空")
    private Integer sort;

    /**
     * 状态
     */
    @Schema(description = "状态")
    private Integer status;

    /**
     * 收款人姓名
     */
    @Schema(description = "收款人姓名")
    @Length(max = 50, message = "收款人姓名长度不能超过 {max} 个字符")
    private String recvName;

    /**
     * 所属代理商编码列表
     */
    @Schema(description = "所属代理商编码列表")
    private java.util.List<String> agentCodes;

    /**
     * 管理员代理商编码列表
     */
    @Schema(description = "管理员代理商编码列表")
    private java.util.List<String> adminAgentCodes;
}