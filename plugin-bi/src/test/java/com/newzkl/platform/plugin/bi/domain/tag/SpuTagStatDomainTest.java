package com.newzkl.platform.plugin.bi.domain.tag;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpuTagStatDomainTest {
    private final SpuTagStatDomain domain = new SpuTagStatDomain();

    @Test
    void hotSaleRequiresThresholdAndCategoryTopPercent() {
        List<SpuTagMetric> metrics = List.of(
                metric(1L, 200, 0), metric(2L, 150, 0), metric(3L, 120, 0),
                metric(4L, 110, 0), metric(5L, 90, 0), metric(6L, 80, 0));
        Map<Long, Long> categories = Map.of(1L, 100L, 2L, 100L, 3L, 100L,
                4L, 100L, 5L, 100L, 6L, 100L);

        assertEquals(Set.of(1L, 2L), domain.hotSale(metrics, categories, 100, 20));
    }

    @Test
    void hotSaleTopPercentUsesAtLeastOneSlot() {
        List<SpuTagMetric> metrics = List.of(metric(1L, 200, 0), metric(2L, 150, 0), metric(3L, 120, 0));
        Map<Long, Long> categories = Map.of(1L, 100L, 2L, 100L, 3L, 100L);

        assertEquals(Set.of(1L), domain.hotSale(metrics, categories, 100, 20));
    }

    @Test
    void hotSaleIgnoresZeroOrderSpu() {
        List<SpuTagMetric> metrics = List.of(metric(1L, 200, 0), metric(2L, 0, 5));
        Map<Long, Long> categories = Map.of(1L, 100L, 2L, 100L);

        assertEquals(Set.of(1L), domain.hotSale(metrics, categories, 100, 20));
    }

    @Test
    void lowAfterSalesRequiresCeilingAndBelowCategoryAverage() {
        List<SpuTagMetric> metrics = List.of(
                metric(1L, 200, 2), metric(2L, 150, 3), metric(3L, 120, 6), metric(4L, 100, 10),
                metric(5L, 0, 5));
        Map<Long, Long> categories = Map.of(1L, 100L, 2L, 100L, 3L, 100L, 4L, 100L, 5L, 100L);

        assertEquals(Set.of(1L, 2L), domain.lowAfterSales(metrics, categories, 50, new BigDecimal("5")));
    }

    @Test
    void lowAfterSalesExcludesSpuBelowOrderThreshold() {
        List<SpuTagMetric> metrics = List.of(metric(1L, 200, 2), metric(2L, 40, 1));
        Map<Long, Long> categories = Map.of(1L, 100L, 2L, 100L);

        assertEquals(Set.of(1L), domain.lowAfterSales(metrics, categories, 50, new BigDecimal("5")));
    }

    private SpuTagMetric metric(Long spuId, long pay, long afterSale) {
        return new SpuTagMetric(spuId, pay, afterSale);
    }
}
