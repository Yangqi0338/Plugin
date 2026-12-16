package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeMonthTrendTest {

    @Mock
    private BiStatSumDomain statSumDomain;

    @Test
    void aggregatesSettlementByChannelScopeAndSalesOrdersByFirstPayDay() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setChannelIds(Set.of(10L, 20L));
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        ArgumentCaptor<Map<String, Object>> settlementFiltersCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<QuerySupport> settlementQuery = ArgumentCaptor.forClass(QuerySupport.class);
        when(statSumDomain.sumAcrossTablesByTime(eq(ChannelHomeDO.class), settlementFiltersCaptor.capture(),
                any(), any(), settlementQuery.capture())).thenReturn(rows(
                row("stat_date", "2026-12-03", "income", Money.of(10000L)),
                row("stat_date", "2026-12-03", "income", Money.of(6000L)),
                row("stat_date", "2026-11-05", "income", Money.of(4000L)),
                row("stat_date", "2026-11-20", "income", Money.of(5000L))));
        ArgumentCaptor<QuerySupport> orderQuery = ArgumentCaptor.forClass(QuerySupport.class);
        when(statSumDomain.sumAcrossTablesByTime(eq(OverviewDO.class), anyMap(), any(), any(),
                orderQuery.capture())).thenReturn(rows(
                row("fact_id", 1L, "first_date", "2026-12-02"),
                row("fact_id", 2L, "first_date", "2026-12-02"),
                row("fact_id", 3L, "first_date", "2026-11-10")));

        MmtHomeMonthTrendRes res = new MmtHomeMonthTrendDomainImpl(statSumDomain).monthTrend(scope, now);

        Map<String, Object> settlementFilters = settlementFiltersCaptor.getValue();
        assertEquals(Set.of(10L, 20L), settlementFilters.get("user_id"));
        assertEquals(BiEventType.CHANNEL_INCOME.name(), settlementFilters.get("event_type"));
        assertEquals(Boolean.TRUE, settlementFilters.get("member_order"));
        assertTrue(orderQuery.getValue().getGroupField().contains("fact_id"));
        assertTrue(orderQuery.getValue().getField().stream().anyMatch(field -> field.contains("MIN(DATE_FORMAT")));

        assertEquals(15, res.getCurrentDays().size());
        assertEquals(15, res.getPreviousDays().size());
        assertEquals("2026-12-01", res.getCurrentDays().getFirst().getDate());
        assertEquals("2026-12-15", res.getCurrentDays().getLast().getDate());
        assertEquals("2026-11-01", res.getPreviousDays().getFirst().getDate());
        assertEquals("2026-11-15", res.getPreviousDays().getLast().getDate());
        assertEquals(16000L, day(res.getCurrentDays(), "2026-12-03").getSettlementAmount().getCent());
        assertEquals(2, day(res.getCurrentDays(), "2026-12-02").getSalesOrderCount());
        assertEquals(4000L, day(res.getPreviousDays(), "2026-11-05").getSettlementAmount().getCent());
        assertEquals(1, day(res.getPreviousDays(), "2026-11-10").getSalesOrderCount());
        assertEquals(16000L, res.getSettlementAmount().getCurrent().getCent());
        assertEquals(4000L, res.getSettlementAmount().getPrevious().getCent());
        assertEquals(new BigDecimal("300.00"), res.getSettlementAmount().getChangePercent());
        assertEquals(2, res.getSalesOrderCount().getCurrent());
        assertEquals(1, res.getSalesOrderCount().getPrevious());
        assertEquals(new BigDecimal("100.00"), res.getSalesOrderCount().getChangePercent());
    }

    @Test
    void fillsShortMonthAndZeroValues() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setChannelIds(Set.of(10L));
        LocalDateTime now = LocalDateTime.of(2026, 3, 31, 12, 0);
        when(statSumDomain.sumAcrossTablesByTime(eq(ChannelHomeDO.class), anyMap(), any(), any(), any()))
                .thenReturn(null);
        when(statSumDomain.sumAcrossTablesByTime(eq(OverviewDO.class), anyMap(), any(), any(), any()))
                .thenReturn(null);

        MmtHomeMonthTrendRes res = new MmtHomeMonthTrendDomainImpl(statSumDomain).monthTrend(scope, now);

        assertEquals(31, res.getCurrentDays().size());
        assertEquals(28, res.getPreviousDays().size());
        assertEquals("2026-03-31", res.getCurrentDays().getLast().getDate());
        assertEquals("2026-02-28", res.getPreviousDays().getLast().getDate());
        assertEquals(0L, res.getSettlementAmount().getCurrent().getCent());
        assertEquals(0, res.getSalesOrderCount().getCurrent());
        assertEquals(0, res.getSalesOrderCount().getPrevious());
        assertEquals(0, res.getSettlementAmount().getChangePercent().compareTo(BigDecimal.ZERO));
    }

    @Test
    void emptyScopeReturnsZeroSeriesWithoutQueryingFacts() {
        MmtHomeScope scope = new MmtHomeScope();
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);

        MmtHomeMonthTrendRes res = new MmtHomeMonthTrendDomainImpl(statSumDomain).monthTrend(scope, now);

        assertEquals(15, res.getCurrentDays().size());
        assertEquals(15, res.getPreviousDays().size());
        assertTrue(res.getCurrentDays().stream().allMatch(item -> item.getSettlementAmount().getCent() == 0L
                && item.getSalesOrderCount() == 0));
        assertTrue(res.getPreviousDays().stream().allMatch(item -> item.getSettlementAmount().getCent() == 0L
                && item.getSalesOrderCount() == 0));
        assertEquals(0L, res.getSettlementAmount().getCurrent().getCent());
        assertEquals(0L, res.getSettlementAmount().getPrevious().getCent());
        assertEquals(0, res.getSalesOrderCount().getCurrent());
        assertEquals(0, res.getSalesOrderCount().getPrevious());
        assertEquals(new BigDecimal("0.00"), res.getSettlementAmount().getChangePercent());
        assertEquals(new BigDecimal("0.00"), res.getSalesOrderCount().getChangePercent());
        verifyNoInteractions(statSumDomain);
    }

    @Test
    void skipsSettlementQueryWhenChannelScopeEmpty() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L));
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        when(statSumDomain.sumAcrossTablesByTime(eq(OverviewDO.class), anyMap(), any(), any(), any()))
                .thenReturn(null);

        MmtHomeMonthTrendRes res = new MmtHomeMonthTrendDomainImpl(statSumDomain).monthTrend(scope, now);

        assertEquals(0L, res.getSettlementAmount().getCurrent().getCent());
        assertEquals(new BigDecimal("0.00"), res.getSettlementAmount().getChangePercent());
        verify(statSumDomain, never()).sumAcrossTablesByTime(eq(ChannelHomeDO.class), anyMap(), any(), any(), any());
    }

    private MmtHomeMonthTrendRes.DayItem day(List<MmtHomeMonthTrendRes.DayItem> days, String date) {
        return days.stream().filter(item -> date.equals(item.getDate())).findFirst().orElseThrow();
    }

    private BizCountMap rows(Map<String, Object>... rows) {
        BizCountMap map = new BizCountMap();
        for (Map<String, Object> row : rows) {
            map.add(row);
        }
        return map;
    }

    private Map<String, Object> row(Object... kv) {
        Map<String, Object> row = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            row.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return row;
    }
}
