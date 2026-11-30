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

package top.continew.admin.controller.agent;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import top.continew.starter.extension.crud.annotation.CrudRequestMapping;
import top.continew.starter.extension.crud.enums.Api;
import top.continew.starter.extension.crud.model.query.PageQuery;
import top.continew.starter.extension.crud.model.resp.BasePageResp;
import top.continew.admin.common.controller.BaseController;
import top.continew.admin.education.model.query.AgentQuery;
import top.continew.admin.education.model.req.AgentReq;
import top.continew.admin.education.model.resp.AgentResp;
import top.continew.admin.education.model.resp.AgentDetailResp;
import top.continew.admin.education.service.AgentService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 代理商管理 API
 *
 * @author don
 * @since 2025/01/09
 */
@Tag(name = "代理商管理 API")
@RestController
@CrudRequestMapping(value = "/agent/manager", api = {Api.GET, Api.CREATE, Api.UPDATE, Api.DELETE, Api.EXPORT})
public class AgentController extends BaseController<AgentService, AgentResp, AgentDetailResp, AgentQuery, AgentReq> {

    /**
     * 分页查询代理商列表
     *
     * @param query     查询条件
     * @param pageQuery 分页查询条件
     * @return 分页列表信息
     */
    @Operation(summary = "分页查询代理商列表", description = "分页查询代理商列表")
    @GetMapping("/page")
    public BasePageResp<AgentResp> page(AgentQuery query, PageQuery pageQuery) {
        return baseService.page(query, pageQuery);
    }

    /**
     * 获取代理商下拉选项列表
     *
     * @return 代理商选项列表（仅包含启用状态的代理商）
     */
    @Operation(summary = "获取代理商选项列表", description = "获取所有启用状态的代理商的编码和名称，用于下拉选择")
    @GetMapping("/options")
    public List<Map<String, String>> listOptions() {
        AgentQuery query = new AgentQuery();
        query.setStatus(1); // 只查询启用状态的代理商

        // 创建排序条件（按名称排序）
        PageQuery pageQuery = new PageQuery();
        pageQuery.setSort(new String[]{"name", "asc"});

        List<AgentResp> agents = baseService.list(query, pageQuery);
        return agents.stream()
            .map(agent -> Map.of(
                "code", agent.getCode(),
                "name", agent.getName()
            ))
            .collect(Collectors.toList());
    }
}


