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

package top.continew.admin.controller.mini;

import cn.dev33.satoken.SaManager;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import top.continew.admin.common.satoken.StpMiniUtil;
import top.continew.admin.education.enums.TransactionTypeEnum;
import top.continew.admin.education.mapper.TransactionMapper;
import top.continew.admin.education.model.entity.TransactionDO;
import top.continew.admin.education.service.AccountService;
import top.continew.starter.web.model.R;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Mini端代理商账户接口
 *
 * @author Claude
 * @since 2026/11/24
 */
@Slf4j
@Tag(name = "Mini端代理商账户接口")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mini/agent")
public class MiniAgentController {

    private final AccountService accountService;
    private final TransactionMapper transactionMapper;

    @Operation(summary = "获取代理商余额", description = "获取当前登录代理商的账户余额信息")
    @GetMapping("/balance")
    public R<?> getBalance() {
        try {
            // 从 Token 获取 agentCode
            String authHeader = SaManager.getSaTokenContext().getRequest().getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return R.fail("401", "请先登录");
            }
            String token = authHeader.substring(7);
            Object loginId = StpMiniUtil.getStpLogic().getLoginIdByToken(token);
            if (loginId == null) {
                return R.fail("401", "登录已过期，请重新登录");
            }
            String agentCode = loginId.toString();

            log.info("获取代理商余额: agentCode={}", agentCode);

            Map<String, Object> balance = accountService.getAgentBalance(agentCode);
            return R.ok(balance);

        } catch (Exception e) {
            log.error("获取代理商余额失败", e);
            return R.fail("500", "获取余额失败：" + e.getMessage());
        }
    }

    @Operation(summary = "查询交易记录", description = "分页查询当前登录代理商的交易记录")
    @GetMapping("/transactions")
    public R<?> getTransactions(
            @Parameter(description = "交易类型（可选）") @RequestParam(required = false) String transType,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "10") Integer size) {
        try {
            // 从 Token 获取 agentCode
            String authHeader = SaManager.getSaTokenContext().getRequest().getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return R.fail("401", "请先登录");
            }
            String token = authHeader.substring(7);
            Object loginId = StpMiniUtil.getStpLogic().getLoginIdByToken(token);
            if (loginId == null) {
                return R.fail("401", "登录已过期，请重新登录");
            }
            String agentCode = loginId.toString();

            log.info("查询交易记录: agentCode={}, transType={}, page={}, size={}",
                    agentCode, transType, page, size);

            // 构建查询条件
            LambdaQueryWrapper<TransactionDO> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TransactionDO::getUserId, agentCode)
                   .eq(TransactionDO::getUserType, "agent");

            if (transType != null && !transType.isEmpty()) {
                wrapper.eq(TransactionDO::getTransType, transType);
            }

            wrapper.orderByDesc(TransactionDO::getCreateTime);

            // 分页查询
            Page<TransactionDO> pageParam = new Page<>(page, size);
            Page<TransactionDO> result = transactionMapper.selectPage(pageParam, wrapper);

            // 转换为前端需要的格式
            List<Map<String, Object>> records = result.getRecords().stream().map(trans -> {
                Map<String, Object> record = new HashMap<>();
                record.put("id", trans.getId());
                record.put("transType", trans.getTransType());
                record.put("transTypeName", TransactionTypeEnum.valueOf(
                    trans.getTransType().toUpperCase().replace("_", "")).getName());
                record.put("amount", trans.getAmount());
                record.put("balance", trans.getBalance());
                record.put("remark", trans.getRemark());
                record.put("createTime", trans.getCreateTime());
                return record;
            }).collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("records", records);
            response.put("total", result.getTotal());
            response.put("page", result.getCurrent());
            response.put("size", result.getSize());

            return R.ok(response);

        } catch (Exception e) {
            log.error("查询交易记录失败", e);
            return R.fail("500", "查询失败：" + e.getMessage());
        }
    }
}
