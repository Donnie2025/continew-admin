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

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.continew.admin.common.context.UserContextHolder;
import top.continew.admin.education.enums.AccountTypeEnum;
import top.continew.admin.education.enums.TransactionDirectionEnum;
import top.continew.admin.education.enums.TransactionTypeEnum;
import top.continew.admin.education.enums.UserType;
import top.continew.admin.education.mapper.AccountMapper;
import top.continew.admin.education.mapper.TransactionMapper;
import top.continew.admin.education.model.entity.AccountDO;
import top.continew.admin.education.model.entity.TransactionDO;
import top.continew.admin.education.model.resp.AccountResp;
import top.continew.admin.education.service.AccountService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 账户业务实现
 *
 * @author continew-org
 * @since 2026-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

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
    public Map<String, Object> getCurrentStudentAccountBalance() {
        Map<String, Object> result = new HashMap<>();
        result.put("accountId", null);
        result.put("balance", 0);

        try {
            Long studentId = UserContextHolder.getUserId();
            if (studentId == null) {
                log.warn("用户未登录，无法获取账户余额");
                return result;
            }

            log.info("查询学生账户余额: studentId={}", studentId);

            // 优先查找有余额的账户
            AccountDO account = findAccountWithBalance(studentId);
            if (account != null) {
                result.put("accountId", account.getId());
                result.put("balance", account.getBalance().intValue());
                log.info("找到学生可用账户: studentId={}, accountId={}, balance={}",
                    studentId, account.getId(), account.getBalance());
                return result;
            }

            // 没有余额时，查找最近创建的有效账户
            account = findLatestActiveAccount(studentId);
            if (account != null) {
                result.put("accountId", account.getId());
                result.put("balance", account.getBalance() != null ? account.getBalance().intValue() : 0);
                log.info("学生有账户但余额为0: studentId={}, accountId={}", studentId, account.getId());
            } else {
                log.warn("学生没有可用的课时账户，自动创建默认账户: studentId={}", studentId);
                account = createDefaultAccount(studentId);
                result.put("accountId", account.getId());
                result.put("balance", 0);
                log.info("已为学生创建默认课时账户: studentId={}, accountId={}", studentId, account.getId());
            }

            return result;
        } catch (Exception e) {
            log.error("获取学生账户余额失败", e);
            return result;
        }
    }

    @Override
    public List<AccountResp> getStudentAccounts(Long studentId) {
        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getStatus, 1)
            .orderByAsc(AccountDO::getAccountType);

        List<AccountDO> accounts = accountMapper.selectList(wrapper);

        return accounts.stream()
            .map(this::convertToResp)
            .collect(Collectors.toList());
    }

    @Override
    public AccountResp getStudentAccountByType(Long studentId, AccountTypeEnum accountType) {
        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getAccountType, accountType.getCode())
            .eq(AccountDO::getStatus, 1)
            .last("LIMIT 1");

        AccountDO account = accountMapper.selectOne(wrapper);
        return account != null ? convertToResp(account) : null;
    }

    /**
     * 查找有余额的账户（按余额降序）
     */
    private AccountDO findAccountWithBalance(Long studentId) {
        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getStatus, 1)
            .gt(AccountDO::getBalance, BigDecimal.ZERO)
            .orderByDesc(AccountDO::getBalance)
            .last("LIMIT 1");

        return accountMapper.selectOne(wrapper);
    }

    /**
     * 查找最近创建的有效账户
     */
    private AccountDO findLatestActiveAccount(Long studentId) {
        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.STUDENT.getValue())
            .eq(AccountDO::getUserId, studentId)
            .eq(AccountDO::getStatus, 1)
            .orderByDesc(AccountDO::getCreateTime)
            .last("LIMIT 1");

        return accountMapper.selectOne(wrapper);
    }

    /**
     * 创建默认课时账户
     */
    private AccountDO createDefaultAccount(Long studentId) {
        AccountDO account = new AccountDO();
        account.setUserType(UserType.STUDENT.getValue());
        account.setUserId(studentId);
        account.setAccountType("PAID");
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(1);
        account.setRemark("系统自动创建的付费课时账户");
        accountMapper.insert(account);
        return account;
    }

    @Override
    public Map<String, Object> getAgentBalance(String agentCode) {
        Map<String, Object> result = new HashMap<>();
        result.put("agentCode", agentCode);
        result.put("balance", 0);
        result.put("accountId", null);

        try {
            log.info("查询代理商账户余额: agentCode={}", agentCode);

            // 获取代理商信息
            top.continew.admin.education.model.entity.AgentDO agent = getAgentByCode(agentCode);

            // 查询代理商 CLASSIN 账户
            LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AccountDO::getUserType, UserType.AGENT.getValue())
                .eq(AccountDO::getUserId, agent.getId())
                .eq(AccountDO::getAccountType, AccountTypeEnum.CLASSIN.getCode())
                .eq(AccountDO::getStatus, 1)
                .last("LIMIT 1");

            AccountDO account = accountMapper.selectOne(wrapper);

            if (account != null) {
                result.put("accountId", account.getId());
                result.put("balance", account.getBalance());
                result.put("agentName", account.getUserName());
                log.info("找到代理商账户: agentCode={}, agentId={}, accountId={}, balance={}",
                    agentCode, agent.getId(), account.getId(), account.getBalance());
            } else {
                // 自动创建代理商账户
                account = createAgentAccount(agentCode);
                result.put("accountId", account.getId());
                result.put("balance", BigDecimal.ZERO);
                result.put("agentName", account.getUserName());
                log.info("已为代理商创建账户: agentCode={}, agentId={}, accountId={}",
                    agentCode, agent.getId(), account.getId());
            }

            return result;
        } catch (Exception e) {
            log.error("获取代理商账户余额失败: agentCode={}", agentCode, e);
            return result;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> rechargeAgent(String agentCode, BigDecimal amount, String remark) {
        log.info("代理商充值: agentCode={}, amount={}", agentCode, amount);

        // 获取代理商信息
        top.continew.admin.education.model.entity.AgentDO agent = getAgentByCode(agentCode);
        Long agentId = agent.getId();
        String agentName = agent.getName();

        // 获取或创建代理商账户
        LambdaQueryWrapper<AccountDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountDO::getUserType, UserType.AGENT.getValue())
            .eq(AccountDO::getUserId, agentCode)
            .eq(AccountDO::getAccountType, AccountTypeEnum.CLASSIN.getCode())
            .eq(AccountDO::getStatus, 1)
            .last("LIMIT 1");

        AccountDO account = accountMapper.selectOne(wrapper);
        if (account == null) {
            account = createAgentAccount(agentCode);
        }

        // 增加余额
        BigDecimal newBalance = account.getBalance().add(amount);
        account.setBalance(newBalance);
        account.setUpdateUser(UserContextHolder.getUserId());
        accountMapper.updateById(account);

        // 创建交易记录
        TransactionDO transaction = new TransactionDO();
        transaction.setAccountId(account.getId());
        transaction.setUserType(UserType.AGENT.getValue());
        transaction.setUserId(agentId);
        transaction.setUserName(agentName);
        transaction.setTransType(TransactionTypeEnum.AGENT_RECHARGE.getCode());
        transaction.setDirection(TransactionDirectionEnum.CREDIT.getCode());
        transaction.setAmount(amount);
        transaction.setBalance(newBalance);
        transaction.setCashAmount(amount);
        transaction.setRemark(remark != null ? remark : "管理员充值");
        transaction.setCreateUser(UserContextHolder.getUserId());
        transactionMapper.insert(transaction);

        log.info("代理商充值成功: agentCode={}, agentId={}, amount={}, newBalance={}, transactionId={}",
            agentCode, agentId, amount, newBalance, transaction.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("agentCode", agentCode);
        result.put("accountId", account.getId());
        result.put("balanceAfter", newBalance);
        result.put("transactionId", transaction.getId());

        return result;
    }

    /**
     * 创建代理商账户
     */
    private AccountDO createAgentAccount(String agentCode) {
        // 获取代理商信息
        top.continew.admin.education.model.entity.AgentDO agent = getAgentByCode(agentCode);

        AccountDO account = new AccountDO();
        account.setUserType(UserType.AGENT.getValue());
        account.setUserId(agent.getId());
        account.setUserName(agent.getName());
        account.setAccountType(AccountTypeEnum.CLASSIN.getCode());
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(1);
        account.setRemark("系统自动创建的代理商教室账户");
        account.setCreateUser(UserContextHolder.getUserId() != null ? UserContextHolder.getUserId() : 1L);
        accountMapper.insert(account);
        return account;
    }

    /**
     * 转换实体为响应对象
     */
    private AccountResp convertToResp(AccountDO account) {
        AccountResp resp = new AccountResp();
        BeanUtil.copyProperties(account, resp);
        resp.setAccountTypeName(AccountTypeEnum.getDescByCode(account.getAccountType()));
        return resp;
    }
}
