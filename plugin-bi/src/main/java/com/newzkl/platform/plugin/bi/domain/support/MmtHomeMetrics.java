package com.newzkl.platform.plugin.bi.domain.support;

import com.newzkl.platform.base.common.core.model.money.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * MMT 首页指标计算工具
 */
public final class MmtHomeMetrics {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private MmtHomeMetrics() {
    }

    /**
     * 计算环比
     */
    public static BigDecimal changePercent(BigDecimal current, BigDecimal previous) {
        if (current == null && previous == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal safeCurrent = current == null ? BigDecimal.ZERO : current;
        BigDecimal safePrevious = previous == null ? BigDecimal.ZERO : previous;
        if (safeCurrent.compareTo(BigDecimal.ZERO) == 0 && safePrevious.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (safePrevious.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return safeCurrent.subtract(safePrevious)
                .multiply(HUNDRED)
                .divide(safePrevious.abs(), 2, RoundingMode.HALF_UP);
    }

    /**
     * 计算金额环比
     */
    public static BigDecimal changePercent(Money current, Money previous) {
        return changePercent(amountOf(current), amountOf(previous));
    }

    /**
     * 计算数量环比
     */
    public static BigDecimal changePercent(Integer current, Integer previous) {
        return changePercent(current == null ? BigDecimal.ZERO : BigDecimal.valueOf(current),
                previous == null ? BigDecimal.ZERO : BigDecimal.valueOf(previous));
    }

    /**
     * 计算占比
     */
    public static BigDecimal percent(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal safePart = part == null ? BigDecimal.ZERO : part;
        return safePart.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }

    /**
     * 提取金额数值(元)
     */
    public static BigDecimal amountOf(Money money) {
        if (money == null || money.isNull()) {
            return BigDecimal.ZERO;
        }
        return money.getAmount();
    }

    /**
     * 读取聚合结果中的金额
     */
    public static Money moneyOf(Object value) {
        if (value == null) {
            return Money.ZERO;
        }
        if (value instanceof Money money) {
            return money.isNull() ? Money.ZERO : money;
        }
        if (value instanceof Number number) {
            return Money.of(number.longValue());
        }
        return Money.ZERO;
    }

    /**
     * 读取聚合结果中的整数
     */
    public static int intOf(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }

    /**
     * 读取聚合结果中的长整数
     */
    public static long longOf(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0L;
    }

    /**
     * 读取聚合结果中的字符串
     */
    public static String strOf(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
