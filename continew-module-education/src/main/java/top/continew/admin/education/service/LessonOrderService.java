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

package top.continew.admin.education.service;

import top.continew.admin.education.model.entity.LessonOrderDO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 课节订单业务接口
 *
 * @author Claude
 * @since 2026/11/24
 */
public interface LessonOrderService {

    /**
     * 创建课节订单（支持余额扣款、线下支付、免费三种模式）
     *
     * @param lessonId    课节ID
     * @param agentCode   代理商编码
     * @param fee         费用金额
     * @param paymentType 支付类型（balance/offline/free）
     * @param remark      备注
     * @return 订单记录
     */
    LessonOrderDO createOrder(Long lessonId, String agentCode, BigDecimal fee, String paymentType, String remark);

    /**
     * 处理退款（取消课节时调用）
     *
     * @param lessonId  课节ID
     * @param agentCode 代理商编码
     * @param remark    退款原因
     */
    void refundOrder(Long lessonId, String agentCode, String remark);

    /**
     * 根据课节ID查询订单列表
     *
     * @param lessonId 课节ID
     * @return 订单列表
     */
    List<LessonOrderDO> getOrdersByLessonId(Long lessonId);

    /**
     * 根据代理商编码查询订单列表
     *
     * @param agentCode 代理商编码
     * @return 订单列表
     */
    List<LessonOrderDO> getOrdersByAgentCode(String agentCode);
}
