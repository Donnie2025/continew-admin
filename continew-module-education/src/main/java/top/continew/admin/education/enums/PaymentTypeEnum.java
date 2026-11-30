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
 * 支付类型枚举
 *
 * @author Claude
 * @since 2026/11/24
 */
@Getter
@RequiredArgsConstructor
public enum PaymentTypeEnum {

    /**
     * 余额扣款
     */
    BALANCE("balance", "余额扣款"),

    /**
     * 线下支付
     */
    OFFLINE("offline", "线下支付"),

    /**
     * 免费
     */
    FREE("free", "免费");

    /**
     * 类型编码
     */
    private final String code;

    /**
     * 类型描述
     */
    private final String desc;

    /**
     * 根据编码获取支付类型描述
     *
     * @param code 类型编码
     * @return 类型描述，未找到返回编码本身
     */
    public static String getDescByCode(String code) {
        for (PaymentTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type.desc;
            }
        }
        return code;
    }

    /**
     * 根据编码获取枚举实例
     *
     * @param code 类型编码
     * @return 枚举实例，未找到返回null
     */
    public static PaymentTypeEnum fromCode(String code) {
        for (PaymentTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
