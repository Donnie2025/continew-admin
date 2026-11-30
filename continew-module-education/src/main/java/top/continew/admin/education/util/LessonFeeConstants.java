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

package top.continew.admin.education.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 课节费用计算工具类
 *
 * @author Claude
 * @since 2026/11/24
 */
public class LessonFeeConstants {

    /**
     * 单人课节费率：2元/人/小时
     */
    public static final BigDecimal SINGLE_RATE_PER_HOUR = new BigDecimal("2.00");

    /**
     * 多人课节费率：4元/人/小时
     */
    public static final BigDecimal MULTIPLE_RATE_PER_HOUR = new BigDecimal("4.00");

    /**
     * 最小计费单位：30分钟
     */
    public static final int MIN_BILLING_MINUTES = 30;

    /**
     * 分钟数转小时的除数
     */
    public static final int MINUTES_PER_HOUR = 60;

    private LessonFeeConstants() {
        // 工具类不允许实例化
    }

    /**
     * 计算课节费用
     *
     * @param duration 课节时长（分钟）
     * @param seatNum  人数
     * @return 费用金额
     */
    public static BigDecimal calculateFee(Integer duration, Integer seatNum) {
        if (duration == null || duration <= 0 || seatNum == null || seatNum <= 0) {
            return BigDecimal.ZERO;
        }

        // 向上取整到30分钟
        int billingMinutes = (int)Math.ceil((double)duration / MIN_BILLING_MINUTES) * MIN_BILLING_MINUTES;

        // 转换为小时
        BigDecimal hours = BigDecimal.valueOf(billingMinutes)
            .divide(BigDecimal.valueOf(MINUTES_PER_HOUR), 2, RoundingMode.HALF_UP);

        // 根据人数选择费率
        BigDecimal ratePerHour = seatNum == 1 ? SINGLE_RATE_PER_HOUR : MULTIPLE_RATE_PER_HOUR;

        // 总费用 = 小时数 × 单价 × 人数
        return hours.multiply(ratePerHour)
            .multiply(BigDecimal.valueOf(seatNum))
            .setScale(2, RoundingMode.HALF_UP);
    }
}
