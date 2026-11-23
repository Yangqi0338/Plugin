package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.plugin.bi.domain.repository.SupplierMarketOverviewRepository;
import com.newzkl.platform.plugin.bi.model.dto.SupplierMarketMetrics;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SupplierMarketOverviewDomainTest {

    private final SupplierMarketOverviewRepository repository = mock(SupplierMarketOverviewRepository.class);
    private final SupplierMarketOverviewDomain domain = new SupplierMarketOverviewDomain(repository);
    private final LocalDate today = LocalDate.of(2026, 11, 23);

    @Test
    void returnsScopedCountsAndSevenDayConversionAsPercentage() {
        when(repository.marketNames(42L)).thenReturn(List.of("A", "B"));
        when(repository.metrics(42L, today)).thenReturn(new SupplierMarketMetrics(4L, 2L, 3L, 1L, 2L));

        var result = domain.overview(42L, today);

        assertThat(result.marketNames()).containsExactly("A", "B");
        assertThat(result.goodsCount()).isEqualTo(4);
        assertThat(result.todaySelectionCount()).isEqualTo(2);
        assertThat(result.selectionConversionRate()).isEqualByComparingTo(new BigDecimal("33.33"));
        assertThat(result.sellingChannelCount()).isEqualTo(2);
    }

    @Test
    void returnsZerosWhenSupplierHasNoMarkets() {
        when(repository.marketNames(42L)).thenReturn(List.of());
        when(repository.metrics(42L, today)).thenReturn(new SupplierMarketMetrics(0L, 0L, 0L, 0L, 0L));

        var result = domain.overview(42L, today);

        assertThat(result.marketNames()).isEmpty();
        assertThat(result.selectionConversionRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.sellingChannelCount()).isZero();
    }
}
