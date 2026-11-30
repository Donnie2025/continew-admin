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

package top.continew.admin.education.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.continew.admin.common.context.UserContextHolder;
import top.continew.admin.education.enums.*;
import top.continew.admin.education.mapper.AccountMapper;
import top.continew.admin.education.mapper.LessonOrderMapper;
import top.continew.admin.education.mapper.TransactionMapper;
import top.continew.admin.education.model.entity.AccountDO;
import top.continew.admin.education.model.entity.LessonOrderDO;
import top.continew.admin.education.model.entity.TransactionDO;
import top.continew.admin.education.service.LessonOrderService;
import top.continew.starter.core.exception.BusinessException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 课节订单业务实现
 *
 * @author Claude
 * @since 2026/11/24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonOrderServiceImpl implements LessonOrderService {

    private final LessonOrderMapper lessonOrderMapper;
    private final AccountMapper accountMapper;
    private final TransactionMapper transactionMapper;
    private final top.continew.admin.education.mapper.AgentMapper agentMapper;

    /**
     * 根据代理商编码获取代理商信息
     */
    private top.continew.admin.education.model.entity.AgentDO getAgentByCode(String agentCode) {
        if (agentCode == null || agentCode.isEmpty()) {
            throw new IllegalArgumentException("代理商编码不能为空");
        }

        LambdaQueryWrapper<top.continew.admin.education.model.entity.AgentDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(top.continew.admin.education.model.entity.AgentDO::getCode, agentCode)
            .eq(top.continew.admin.education.model.entity.AgentDO::getStatus, 1)
            .last("LIMIT 1");

        top.continew.admin.education.model.entity.AgentDO agent = agentMapper.selectOne(wrapper);
        if (agent == null) {
            throw new IllegalArgumentException("代理商不存在或已禁用: " + agentCode);
        }
        return agent;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LessonOrderDO createOrder(Long lessonId, String agentCode, BigDecimal fee,
                                     String paymentType, String remark) {
        log.info("创建课节订单: lessonId={}, agentCode={}, fee={}, paymentType={}",
                lessonId, agentCode, fee, paymentType);

        // 生成订单号
        String orderNo = generateOrderNo();

        // 创建订单记录
        LessonOrderDO order = new LessonOrderDO();
        order.setLessonId(lessonId);
        order.setAgentCode(agentCode);
        order.setOrderNo(orderNo);
        order.setOrderType(OrderTypeEnum.INITIAL.getCode());
        order.setFee(fee);
        order.setPaymentType(paymentType);
        order.setRemark(remark);
        order.setCreateUser(UserContextHolder.getUserId());

        // 根据支付类型处理
        if (PaymentTypeEnum.BALANCE.getCode().equals(paymentType)) {
            // 余额扣款模式
            processBalancePayment(order, agentCode, fee);
        } else {
            // 线下支付或免费模式，直接标记为已支付
            order.setPaymentStatus(PaymentStatusEnum.PAID.getCode());
            order.setPaymentTime(LocalDateTime.now());
        }

        lessonOrderMapper.insert(order);
        log.info("课节订单创建成功: orderNo={}, orderId={}", orderNo, order.getId());

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundOrder(Long lessonId, String agentCode, String remark) {
        log.info("处理课节退款: lessonId={}, agentCode={}", lessonId, agentCode);

        // 查询原订单（initial类型且已支付）
        LambdaQueryWrapper<LessonOrderDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LessonOrderDO::getLessonId, lessonId)
               .eq(LessonOrderDO::getAgentCode, agentCode)
               .eq(LessonOrderDO::getOrderType, OrderTypeEnum.INITIAL.getCode())
               .eq(LessonOrderDO::getPaymentStatus, PaymentStatusEnum.PAID.getCode())
               .orderByDesc(LessonOrderDO::getCreateTime)
               .last("LIMIT 1");

        LessonOrderDO originalOrder = lessonOrderMapper.selectOne(wrapper);
        if (originalOrder == null) {
            log.warn("未找到需要退款的订单: lessonId={}, agentCode={}", lessonId, agentCode);
            return;
        }

        // 只有余额扣款的订单才需要退款
        if (PaymentTypeEnum.BALANCE.getCode().equals(originalOrder.getPaymentType())) {
            processRefund(originalOrder, agentCode, remark);
        }

        // 更新原订单状态为已取消
        originalOrder.setPaymentStatus(PaymentStatusEnum.CANCELLED.getCode());
        lessonOrderMapper.updateById(originalOrder);

        log.info("课节退款处理完成: lessonId={}, orderNo={}", lessonId, originalOrder.getOrderNo());
    }

    @Override
    public List<LessonOrderDO> getOrdersByLessonId(Long lessonId) {
        LambdaQueryWrapper<LessonOrderDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LessonOrderDO::getLessonId, lessonId)
               .orderByDesc(LessonOrderDO::getCreateTime);
        return lessonOrderMapper.selectList(wrapper);
    }

    @Override
    public List<LessonOrderDO> getOrdersByAgentCode(String agentCode) {
        LambdaQueryWrapper<LessonOrderDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LessonOrderDO::getAgentCode, agentCode)
               .orderByDesc(LessonOrderDO::getCreateTime);
        return lessonOrderMapper.selectList(wrapper);
    }

    /**
     * 处理余额扣款
     */
    private void processBalancePayment(LessonOrderDO order, String agentCode, BigDecimal fee) {
        // 获取或创建代理商账户
        AccountDO account = getOrCreateAgentAccount(agentCode);

        // 检查余额是否充足
        if (account.getBalance().compareTo(fee) < 0) {
            throw new BusinessException("账户余额不足，当前余额：" + account.getBalance() + "，需要：" + fee);
        }

        // 扣减余额
        BigDecimal newBalance = account.getBalance().subtract(fee);
        account.setBalance(newBalance);
        account.setUpdateUser(UserContextHolder.getUserId());
        accountMapper.updateById(account);

        // 创建交易记录
        TransactionDO transaction = createTransaction(
            account.getId(),
            agentCode,
            TransactionTypeEnum.AGENT_CONSUME.getCode(),
            fee,
            newBalance,
            order.getRemark() != null ? order.getRemark() : "课节扣费"
        );

        // 更新订单状态和关联交易ID
        order.setPaymentStatus(PaymentStatusEnum.PAID.getCode());
        order.setPaymentTime(LocalDateTime.now());
        order.setTransactionId(transaction.getId());

        log.info("余额扣款成功: agentCode={}, fee={}, newBalance={}", agentCode, fee, newBalance);
    }

    /**
     * 处理退款
     */
    private void processRefund(LessonOrderDO originalOrder, String agentCode, String remark) {
        // 获取代理商账户
        AccountDO account = getOrCreateAgentAccount(agentCode);

        // 退回余额
        BigDecimal newBalance = account.getBalance().add(originalOrder.getFee());
        account.setBalance(newBalance);
        account.setUpdateUser(UserContextHolder.getUserId());
        accountMapper.updateById(account);

        // 创建退款交易记录
        TransactionDO transaction = createTransaction(
            account.getId(),
            agentCode,
            TransactionTypeEnum.AGENT_REFUND.getCode(),
            originalOrder.getFee(),
            newBalance,
            remark != null ? remark : "课节退款 - " + originalOrder.getOrderNo()
        );

        // 创建退款订单记录
        LessonOrderDO refundOrder = new LessonOrderDO();
        refundOrder.setLessonId(originalOrder.getLessonId());
        refundOrder.setAgentCode(agentCode);
        refundOrder.setOrderNo(generateOrderNo());
        refundOrder.setOrderType(OrderTypeEnum.REFUND.getCode());
        refundOrder.setFee(originalOrder.getFee().negate()); // 负数表示退款
        refundOrder.setPaymentStatus(PaymentStatusEnum.PAID.getCode());
        refundOrder.setPaymentType(PaymentTypeEnum.BALANCE.getCode());
        refundOrder.setPaymentTime(LocalDateTime.now());
        refundOrder.setTransactionId(transaction.getId());
        refundOrder.setRemark(remark);
        refundOrder.setCreateUser(UserContextHolder.getUserId());
        lessonOrderMapper.insert(refundOrder);

        log.info("退款成功: agentCode={}, fee={}, newBalance={}", agentCode, originalOrder.getFee(), newBalance);
    }

    /**
     * 获取或创建代理商账户
     */
    private AccountDO getOrCreateAgentAccount(String agentCode) {
        // 获取代理商信息
        top.continew.admin.education.model.entity.AgentDO agent = getAgentByCode(agentCode);
        Long agentId = agent.getId();
        String agentName = agent.getName();

        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.AGENT.getValue())
               .eq(AccountDO::getUserId, agentId)
               .eq(AccountDO::getAccountType, AccountTypeEnum.CLASSIN.getCode())
               .eq(AccountDO::getStatus, 1);

        AccountDO account = accountMapper.selectOne(wrapper);

        if (account == null) {
            // 创建新账户
            account = new AccountDO();
            account.setUserType(UserType.AGENT.getValue());
            account.setUserId(agentId);
            account.setUserName(agentName);
            account.setAccountType(AccountTypeEnum.CLASSIN.getCode());
            account.setBalance(BigDecimal.ZERO);
            account.setStatus(1);
            account.setCreateUser(UserContextHolder.getUserId());
            accountMapper.insert(account);
            log.info("创建代理商账户: agentCode={}, agentId={}, accountId={}", agentCode, agentId, account.getId());
        }

        return account;
    }

    /**
     * 创建交易记录
     */
    private TransactionDO createTransaction(Long accountId, String agentCode, String transType,
                                           BigDecimal amount, BigDecimal balance, String remark) {
        // 获取代理商信息
        top.continew.admin.education.model.entity.AgentDO agent = getAgentByCode(agentCode);

        TransactionDO transaction = new TransactionDO();
        transaction.setAccountId(accountId);
        transaction.setUserType(UserType.AGENT.getValue());
        transaction.setUserId(agent.getId());
        transaction.setUserName(agent.getName());
        transaction.setTransType(transType);

        // 设置借贷方向
        if (TransactionTypeEnum.AGENT_CONSUME.getCode().equals(transType)) {
            transaction.setDirection(TransactionDirectionEnum.DEBIT.getCode());
        } else {
            transaction.setDirection(TransactionDirectionEnum.CREDIT.getCode());
        }

        transaction.setAmount(amount);
        transaction.setBalance(balance);
        transaction.setRemark(remark);
        transaction.setCreateUser(UserContextHolder.getUserId());

        transactionMapper.insert(transaction);

        return transaction;
    }

    /**
     * 生成订单号
     */
    private String generateOrderNo() {
        // 格式：LO + YYYYMMDD + 8位随机数
        String dateStr = DateUtil.format(LocalDateTime.now(), "yyyyMMdd");
        String randomStr = IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
        return "LO" + dateStr + randomStr;
    }
}
