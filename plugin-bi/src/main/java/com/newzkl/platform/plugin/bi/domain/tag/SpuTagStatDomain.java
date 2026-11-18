package com.newzkl.platform.plugin.bi.domain.tag;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SPU 统计标签判定
 *
 * <p>纯计算, 不访问存储。类目范围只含有有效支付订单的 SPU。</p>
 */
@Service
public class SpuTagStatDomain {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /**
     * 计算热卖命中集合
     *
     * @param metrics        SPU 指标
     * @param categoryBySpu  SPU 当前三级类目
     * @param minOrders      有效支付订单数下限
     * @param topPercent     类目前百分比
     * @return 命中商品主键
     */
    public Set<Long> hotSale(Collection<SpuTagMetric> metrics, Map<Long, Long> categoryBySpu,
                             int minOrders, int topPercent) {
        Set<Long> hits = new HashSet<>();
        for (List<SpuTagMetric> categoryMetrics : group(metrics, categoryBySpu).values()) {
            List<SpuTagMetric> ranked = categoryMetrics.stream()
                    .sorted(Comparator.comparingLong(SpuTagMetric::payOrderCount).reversed()
                            .thenComparingLong(SpuTagMetric::spuId))
                    .toList();
            int topCount = Math.max(1, (int) Math.ceil(ranked.size() * topPercent / 100.0));
            ranked.stream()
                    .limit(topCount)
                    .filter(metric -> metric.payOrderCount() >= minOrders)
                    .forEach(metric -> hits.add(metric.spuId()));
        }
        return hits;
    }

    /**
     * 计算低售后率命中集合
     *
     * @param metrics            SPU 指标
     * @param categoryBySpu      SPU 当前三级类目
     * @param minOrders          有效支付订单数下限
     * @param maxRatePercent     售后率上限(百分比)
     * @return 命中商品主键
     */
    public Set<Long> lowAfterSales(Collection<SpuTagMetric> metrics, Map<Long, Long> categoryBySpu,
                                   int minOrders, BigDecimal maxRatePercent) {
        Set<Long> hits = new HashSet<>();
        for (List<SpuTagMetric> categoryMetrics : group(metrics, categoryBySpu).values()) {
            BigDecimal average = averageRate(categoryMetrics);
            for (SpuTagMetric metric : categoryMetrics) {
                if (metric.payOrderCount() < minOrders) {
                    continue;
                }
                BigDecimal rate = rate(metric);
                if (rate.compareTo(maxRatePercent) <= 0 && rate.compareTo(average) < 0) {
                    hits.add(metric.spuId());
                }
            }
        }
        return hits;
    }

    private static Map<Long, List<SpuTagMetric>> group(Collection<SpuTagMetric> metrics,
                                                       Map<Long, Long> categoryBySpu) {
        Map<Long, List<SpuTagMetric>> grouped = new HashMap<>();
        for (SpuTagMetric metric : metrics) {
            Long categoryId = categoryBySpu.get(metric.spuId());
            if (categoryId == null || metric.payOrderCount() <= 0) {
                continue;
            }
            grouped.computeIfAbsent(categoryId, key -> new java.util.ArrayList<>()).add(metric);
        }
        return grouped;
    }

    private static BigDecimal averageRate(List<SpuTagMetric> metrics) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SpuTagMetric metric : metrics) {
            sum = sum.add(rate(metric));
        }
        return sum.divide(BigDecimal.valueOf(metrics.size()), 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal rate(SpuTagMetric metric) {
        return BigDecimal.valueOf(metric.afterSaleOrderCount())
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(metric.payOrderCount()), 4, RoundingMode.HALF_UP);
    }
}
