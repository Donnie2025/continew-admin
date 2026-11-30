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
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 课节订单实体
 *
 * @author Claude
 * @since 2026/11/24
 */
@Data
@TableName("edu_lesson_order")
public class LessonOrderDO extends BaseDO {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 课节ID
     */
    private Long lessonId;

    /**
     * 代理商编码
     */
    private String agentCode;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 订单类型（initial:初次创建 supplement:补缴 refund:退款）
     */
    private String orderType;

    /**
     * 费用金额
     */
    private BigDecimal fee;

    /**
     * 支付状态（pending:待支付 paid:已支付 cancelled:已取消）
     */
    private String paymentStatus;

    /**
     * 支付类型（balance:余额扣款 offline:线下支付 free:免费）
     */
    private String paymentType;

    /**
     * 支付时间
     */
    private LocalDateTime paymentTime;

    /**
     * 关联交易记录ID
     */
    private Long transactionId;

    /**
     * 备注
     */
    private String remark;
}
