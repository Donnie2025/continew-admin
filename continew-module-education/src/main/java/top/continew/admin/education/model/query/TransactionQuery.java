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

package top.continew.admin.education.model.query;

import lombok.Data;

import io.swagger.v3.oas.annotations.media.Schema;

import top.continew.starter.data.core.annotation.Query;
import top.continew.starter.data.core.enums.QueryType;
import java.io.Serial;
import java.io.Serializable;

/**
 * 订单查询条件
 *
 * @author don
 * @since 2025/05/10 22:11
 */
@Data
@Schema(description = "订单查询条件")
public class TransactionQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户类型（student-学生 teacher-教师 admin-管理员）
     */
    @Schema(description = "用户类型")
    @Query(type = QueryType.EQ, columns = "user_type")
    private String userType;

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    @Query(type = QueryType.EQ, columns = "user_id")
    private Long userId;

    /**
     * 会员卡ID
     */
    @Schema(description = "会员卡ID")
    @Query(type = QueryType.EQ)
    private Long cardId;

    /**
     * 变动类型（credit:充值, debit:扣费, freeze:冻结, activate:激活, cancel:取消约课, bind:首次绑卡, book_debit:约课扣费）
     */
    @Schema(description = "变动类型（credit:充值, debit:扣费, freeze:冻结, activate:激活, cancel:取消约课, bind:首次绑卡, book_debit:约课扣费）")
    @Query(type = QueryType.EQ)
    private String type;
}