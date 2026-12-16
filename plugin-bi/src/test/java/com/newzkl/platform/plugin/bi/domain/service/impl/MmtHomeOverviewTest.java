package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeOverviewTest {

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private MmtHomeCurrentValueApi currentValueApi;

    @Test
    void aggregatesFormalOrdersPaymentsRefundsAndStoreStatus() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.LAST_7_DAYS, now);
        MmtHomeScope scope = scope();
        when(currentValueApi.storeCount(scope)).thenReturn(10);

        when(statSumDomain.<OverviewDO>sumAcrossTablesByTime(eq(OverviewDO.class), anyMap(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    Map<String, Object> filters = invocation.getArgument(1);
                    String eventType = String.valueOf(filters.get("event_type"));
                    if (BiEventType.STORE_ENTER.name().equals(eventType)) {
                        return rows(Map.of("store_count", 8L));
                    }
                    LocalDateTime start = invocation.getArgument(2);
                    boolean current = start.equals(window.getCurrentStartTime());
                    if (BiEventType.ORDER_CREATE.name().equals(eventType)) {
                        return rows(current ? Map.of("gmv", Money.of(15000L), "order_count", 2L)
                                : Map.of("gmv", Money.ZERO, "order_count", 0L));
                    }
                    if (BiEventType.ORDER_PAY.name().equals(eventType)) {
                        return rows(current ? Map.of("pay_amount", Money.of(9000L), "order_count", 1L)
                                : Map.of("pay_amount", Money.ZERO, "order_count", 0L));
                    }
                    if (BiEventType.MEMBER_REGISTER.name().equals(eventType)) {
                        return rows(Map.of("member_count", current ? 1L : 0L));
                    }
                    return null;
                });
        ArgumentCaptor<Map<String, Object>> refundFiltersCaptor = ArgumentCaptor.forClass(Map.class);
        when(statSumDomain.<MonthSummaryDO>sumAcrossTablesByTime(eq(MonthSummaryDO.class),
                refundFiltersCaptor.capture(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    LocalDateTime start = invocation.getArgument(2);
                    boolean current = start.equals(window.getCurrentStartTime());
                    return rows(current ? Map.of("refund_amount", Money.of(2500L), "order_count", 1L)
                            : Map.of("refund_amount", Money.ZERO, "order_count", 0L));
                });

        MmtHomeOverviewRes res = new MmtHomeStatDomainImpl(statSumDomain, currentValueApi).overview(scope, window);

        assertEquals(Boolean.TRUE, refundFiltersCaptor.getValue().get("member_order"));
        verify(statSumDomain).sumAcrossTablesByTime(eq(OverviewDO.class),
                eq(Map.of("event_type", BiEventType.STORE_ENTER.name())),
                isNull(), eq(window.getPreviousEndDate().atTime(LocalTime.MAX)), any());
        assertEquals(MmtHomePeriod.LAST_7_DAYS, res.getPeriod());
        assertEquals("2026-12-09", res.getStartDate());
        assertEquals("2026-12-15", res.getEndDate());
        assertEquals("2026-12-02", res.getPreviousStartDate());
        assertEquals("2026-12-08", res.getPreviousEndDate());
        assertEquals(15000L, res.getGmv().getCurrent().getCent());
        assertEquals(2, res.getOrderCount().getCurrent());
        assertNull(res.getGmv().getChangePercent());
        assertEquals(9000L, res.getPayAmount().getCurrent().getCent());
        assertEquals(1, res.getPayOrderCount().getCurrent());
        assertEquals(2500L, res.getRefundAmount().getCurrent().getCent());
        assertEquals(1, res.getRefundOrderCount().getCurrent());
        assertEquals(10, res.getStoreCount().getCurrent());
        assertEquals(8, res.getStoreCount().getPrevious());
        assertEquals(new BigDecimal("25.00"), res.getStoreCount().getChangePercent());
        assertEquals(1, res.getNewMemberCount().getCurrent());
        assertNull(res.getNewMemberCount().getChangePercent());
    }

    @Test
    void reportsStoreGrowthWhenPreviousStoreCountAvailable() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY, now);
        MmtHomeScope scope = scope();
        when(currentValueApi.storeCount(scope)).thenReturn(10);
        when(statSumDomain.<OverviewDO>sumAcrossTablesByTime(eq(OverviewDO.class), anyMap(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    Map<String, Object> filters = invocation.getArgument(1);
                    if (BiEventType.STORE_ENTER.name().equals(filters.get("event_type"))) {
                        return rows(Map.of("store_count", 8L));
                    }
                    return rows(Map.of("gmv", Money.ZERO, "order_count", 0L));
                });
        when(statSumDomain.<MonthSummaryDO>sumAcrossTablesByTime(eq(MonthSummaryDO.class), anyMap(), any(), any(), any()))
                .thenReturn(rows(Map.of("refund_amount", Money.ZERO, "order_count", 0L)));

        MmtHomeOverviewRes res = new MmtHomeStatDomainImpl(statSumDomain, currentValueApi).overview(scope, window);

        assertEquals(10, res.getStoreCount().getCurrent());
        assertEquals(8, res.getStoreCount().getPrevious());
        assertEquals(new BigDecimal("25.00"), res.getStoreCount().getChangePercent());
    }

    @Test
    void emptyScopeReturnsAllZeroWithoutQueryingFacts() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY, now);

        MmtHomeOverviewRes res = new MmtHomeStatDomainImpl(statSumDomain, currentValueApi)
                .overview(new MmtHomeScope(), window);

        BigDecimal zero = new BigDecimal("0.00");
        assertEquals(0L, res.getGmv().getCurrent().getCent());
        assertEquals(0L, res.getGmv().getPrevious().getCent());
        assertEquals(zero, res.getGmv().getChangePercent());
        assertEquals(0, res.getOrderCount().getCurrent());
        assertEquals(zero, res.getOrderCount().getChangePercent());
        assertEquals(0L, res.getPayAmount().getCurrent().getCent());
        assertEquals(zero, res.getPayAmount().getChangePercent());
        assertEquals(0, res.getPayOrderCount().getCurrent());
        assertEquals(zero, res.getPayOrderCount().getChangePercent());
        assertEquals(0L, res.getRefundAmount().getCurrent().getCent());
        assertEquals(zero, res.getRefundAmount().getChangePercent());
        assertEquals(0, res.getRefundOrderCount().getCurrent());
        assertEquals(zero, res.getRefundOrderCount().getChangePercent());
        assertEquals(0, res.getStoreCount().getCurrent());
        assertEquals(0, res.getStoreCount().getPrevious());
        assertEquals(zero, res.getStoreCount().getChangePercent());
        assertEquals(0, res.getNewMemberCount().getCurrent());
        assertEquals(zero, res.getNewMemberCount().getChangePercent());
        assertEquals("2026-12-15", res.getStartDate());
        assertEquals("2026-12-14", res.getPreviousEndDate());
        verifyNoInteractions(statSumDomain, currentValueApi);
    }

    private MmtHomeScope scope() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L));
        scope.setChannelIds(Set.of(2L));
        return scope;
    }

    private BizCountMap rows(Map<String, Object> row) {
        BizCountMap map = new BizCountMap();
        map.add(new HashMap<>(row));
        return map;
    }
}
