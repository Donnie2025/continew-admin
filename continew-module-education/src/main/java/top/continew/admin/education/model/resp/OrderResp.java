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

import lombok.Data;

import io.swagger.v3.oas.annotations.media.Schema;

import top.continew.admin.common.model.resp.BaseResp;
import java.io.Serial;
import java.math.BigDecimal;

/**
 * 订单信息
 *
 * @author don
 * @since 2025/11/26 22:05
 */
@Data
@Schema(description = "订单信息")
public class OrderResp extends BaseResp {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单编号
     */
    @Schema(description = "订单编号")
    private String orderNo;

    /**
     * 用户类型（student-学生 teacher-教师 admin-管理员）
     */
    @Schema(description = "用户类型")
    private String userType;

    /**
     * 用户ID
     */
    @Schema(description = "用户ID")
    private Long userId;

    /**
     * 用户姓名
     */
    @Schema(description = "用户姓名")
    private String userName;

    /**
     * 会员卡ID
     */
    @Schema(description = "会员卡ID")
    private Long cardId;

    /**
     * 会员卡标题
     */
    @Schema(description = "会员卡标题")
    private String cardTitle;

    /**
     * 会员卡类型（TL:次卡有限期 TU:次卡无限期 BL:储蓄卡有限期 BU:储蓄卡无限期）
     */
    @Schema(description = "会员卡类型（TL:次卡有限期 TU:次卡无限期 BL:储蓄卡有限期 BU:储蓄卡无限期）")
    private String cardType;

    /**
     * 订单金额
     */
    @Schema(description = "订单金额")
    private BigDecimal orderPrice;

    /**
     * 课时数量
     */
    @Schema(description = "课时数量")
    private Integer amount;

    /**
     * 支付方式（wechat:微信支付, alipay:支付宝）
     */
    @Schema(description = "支付方式（wechat:微信支付, alipay:支付宝）")
    private String paymentType;

    /**
     * 支付渠道名称
     */
    @Schema(description = "支付渠道名称")
    private String paymentChannelName;

    /**
     * 支付类型（online-在线支付 qrcode-扫码支付 offline-线下支付）
     */
    @Schema(description = "支付类型（online-在线支付 qrcode-扫码支付 offline-线下支付）")
    private String paymentMethod;

    /**
     * 订单状态（PENDING:待确认, COMPLETED:已完成, CANCELLED:已取消）
     */
    @Schema(description = "订单状态（PENDING:待确认, COMPLETED:已完成, CANCELLED:已取消）")
    private String orderStatus;

    /**
     * 关联的学生会员卡ID（下单时创建空白卡）
     */
    @Schema(description = "关联的学生会员卡ID（下单时创建空白卡）")
    private Long stuCardId;

    /**
     * 备注
     */
    @Schema(description = "备注")
    private String remark;

    /**
     * 所属机构ID
     */
    @Schema(description = "所属机构ID")
    private Long institutionId;

    /**
     * 修改人
     */
    @Schema(description = "修改人")
    private Long updateUser;
}