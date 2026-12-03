package com.newzkl.platform.plugin.appmarket.domain.service.support;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;

import java.math.BigDecimal;

/**
 * 应用市场比例校验
 *
 * <p>appmarket 配置比例统一按 0-100 百分数口径校验</p>
 *
 * @author noah
 */
public final class AppMarketRatioValidator {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");

    private AppMarketRatioValidator() {
    }

    /**
     * 校验比例在 0-100 百分数范围内
     *
     * @param ratio 比例, 可空
     * @param fieldName 字段名
     */
    public static void validatePercent(BigDecimal ratio, String fieldName) {
        if (ratio == null) {
            return;
        }
        ThrowsException.isTrue(ratio.compareTo(BigDecimal.ZERO) < 0 || ratio.compareTo(MAX_PERCENT) > 0,
                BaseErrorCode.PARAM, fieldName + "需在 0-100 之间");
    }
}
