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

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import top.continew.starter.extension.crud.model.query.PageQuery;
import top.continew.starter.extension.crud.model.resp.PageResp;
import top.continew.starter.extension.crud.service.BaseServiceImpl;
import top.continew.admin.education.mapper.AgentMapper;
import top.continew.admin.education.model.entity.AgentDO;
import top.continew.admin.education.model.query.AgentQuery;
import top.continew.admin.education.model.req.AgentReq;
import top.continew.admin.education.model.resp.AgentResp;
import top.continew.admin.education.model.resp.AgentDetailResp;
import top.continew.admin.education.service.AgentService;
import top.continew.admin.education.service.AccountService;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 代理商业务实现
 *
 * @author don
 * @since 2026/11/25
 */
@Service
@RequiredArgsConstructor
public class AgentServiceImpl extends BaseServiceImpl<AgentMapper, AgentDO, AgentResp, AgentDetailResp, AgentQuery, AgentReq> implements AgentService {

    private final AccountService accountService;

    @Override
    public PageResp<AgentResp> page(AgentQuery query, PageQuery pageQuery) {
        PageResp<AgentResp> pageResp = super.page(query, pageQuery);

        // 填充余额信息
        if (pageResp != null && pageResp.getList() != null) {
            pageResp.getList().forEach(agent -> {
                try {
                    Map<String, Object> balanceInfo = accountService.getAgentBalance(agent.getCode());
                    Object balance = balanceInfo.get("balance");
                    if (balance != null) {
                        agent.setBalance((BigDecimal) balance);
                    } else {
                        agent.setBalance(BigDecimal.ZERO);
                    }
                } catch (Exception e) {
                    // 获取余额失败时设置为0，不影响列表查询
                    agent.setBalance(BigDecimal.ZERO);
                }
            });
        }

        return pageResp;
    }
}
