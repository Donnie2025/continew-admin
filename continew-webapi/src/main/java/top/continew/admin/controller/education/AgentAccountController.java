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

package top.continew.admin.controller.education;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import top.continew.admin.education.service.AccountService;
import top.continew.starter.web.model.R;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 代理商账户管理 API（管理员端）
 *
 * @author Claude
 * @since 2026/11/24
 */
@Slf4j
@Tag(name = "代理商账户管理 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/education/agent/account")
public class AgentAccountController {

    private final AccountService accountService;

    @Operation(summary = "获取代理商余额", description = "管理员查询指定代理商的账户余额")
    @GetMapping("/balance/{agentCode}")
    public R<Map<String, Object>> getBalance(
            @Parameter(description = "代理商编码") @PathVariable String agentCode) {
        try {
            log.info("管理员查询代理商余额: agentCode={}", agentCode);
            Map<String, Object> balance = accountService.getAgentBalance(agentCode);
            return R.ok(balance);
        } catch (Exception e) {
            log.error("获取代理商余额失败: agentCode={}", agentCode, e);
            return R.fail("500", "获取余额失败：" + e.getMessage());
        }
    }

    @Operation(summary = "代理商充值", description = "管理员为代理商账户充值")
    @PostMapping("/recharge")
    public R<Map<String, Object>> recharge(@Valid @RequestBody RechargeRequest request) {
        try {
            log.info("管理员为代理商充值: agentCode={}, amount={}",
                    request.getAgentCode(), request.getAmount());

            Map<String, Object> result = accountService.rechargeAgent(
                    request.getAgentCode(),
                    request.getAmount(),
                    request.getRemark()
            );

            return R.ok(result);
        } catch (Exception e) {
            log.error("代理商充值失败: agentCode={}, amount={}",
                    request.getAgentCode(), request.getAmount(), e);
            return R.fail("500", "充值失败：" + e.getMessage());
        }
    }

    /**
     * 充值请求对象
     */
    @lombok.Data
    public static class RechargeRequest {

        @NotBlank(message = "代理商编码不能为空")
        @Parameter(description = "代理商编码", required = true)
        private String agentCode;

        @NotNull(message = "充值金额不能为空")
        @DecimalMin(value = "0.01", message = "充值金额必须大于0")
        @Parameter(description = "充值金额", required = true, example = "500.00")
        private BigDecimal amount;

        @Parameter(description = "充值备注", example = "线下充值")
        private String remark;
    }
}
