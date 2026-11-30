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

package top.continew.admin.education.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 支付状态枚举
 *
 * @author Claude
 * @since 2026/11/24
 */
@Getter
@RequiredArgsConstructor
public enum PaymentStatusEnum {

    /**
     * 待支付
     */
    PENDING("pending", "待支付"),

    /**
     * 已支付
     */
    PAID("paid", "已支付"),

    /**
     * 已取消
     */
    CANCELLED("cancelled", "已取消");

    /**
     * 状态编码
     */
    private final String code;

    /**
     * 状态描述
     */
    private final String desc;

    /**
     * 根据编码获取支付状态描述
     *
     * @param code 状态编码
     * @return 状态描述，未找到返回编码本身
     */
    public static String getDescByCode(String code) {
        for (PaymentStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status.desc;
            }
        }
        return code;
    }

    /**
     * 根据编码获取枚举实例
     *
     * @param code 状态编码
     * @return 枚举实例，未找到返回null
     */
    public static PaymentStatusEnum fromCode(String code) {
        for (PaymentStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
