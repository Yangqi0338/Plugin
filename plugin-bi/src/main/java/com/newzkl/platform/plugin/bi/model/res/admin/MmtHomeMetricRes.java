package com.newzkl.platform.plugin.bi.model.res.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * MMT 首页指标对比对象
 */
public final class MmtHomeMetricRes {

    private MmtHomeMetricRes() {
    }

    /**
     * 金额指标
     */
    @Data
    public static class MoneyMetric implements Serializable {

        /** 本期值 */
        private Money current = Money.ZERO;

        /** 上期值 */
        private Money previous = Money.ZERO;

        /** 环比(%) */
        private BigDecimal changePercent;
    }

    /**
     * 数量指标
     */
    @Data
    public static class CountMetric implements Serializable {

        /** 本期值 */
        private Integer current = 0;

        /** 上期值 */
        private Integer previous = 0;

        /** 环比(%) */
        private BigDecimal changePercent;
    }
}
