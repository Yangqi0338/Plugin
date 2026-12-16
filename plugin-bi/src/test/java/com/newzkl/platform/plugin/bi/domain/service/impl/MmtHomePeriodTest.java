package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.application.service.impl.MmtHomeServiceImpl;
import com.newzkl.platform.plugin.bi.application.support.BiCache;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeScopeApi;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeRankDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeStatDomain;
import com.newzkl.platform.plugin.bi.domain.support.MmtHomeMetrics;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.req.admin.MmtHomePeriodReq;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeOverviewRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomePeriodTest {

    @Test
    void independentWindowsAtDecember15() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 30);
        MmtHomeWindow today = MmtHomeWindow.of(MmtHomePeriod.TODAY, now);
        assertEquals(LocalDate.of(2026, 12, 15), today.getCurrentStartDate());
        assertEquals(LocalDate.of(2026, 12, 15), today.getCurrentEndDate());
        assertEquals(LocalDate.of(2026, 12, 14), today.getPreviousStartDate());
        assertEquals(LocalDate.of(2026, 12, 14), today.getPreviousEndDate());
        assertEquals(now, today.getCurrentEndTime());
        assertEquals(LocalDate.of(2026, 12, 14).atTime(LocalTime.MAX), today.getPreviousEndTime());

        MmtHomeWindow last7 = MmtHomeWindow.of(MmtHomePeriod.LAST_7_DAYS, now);
        assertEquals(LocalDate.of(2026, 12, 9), last7.getCurrentStartDate());
        assertEquals(LocalDate.of(2026, 12, 15), last7.getCurrentEndDate());
        assertEquals(LocalDate.of(2026, 12, 2), last7.getPreviousStartDate());
        assertEquals(LocalDate.of(2026, 12, 8), last7.getPreviousEndDate());

        MmtHomeWindow last30 = MmtHomeWindow.of(MmtHomePeriod.LAST_30_DAYS, now);
        assertEquals(LocalDate.of(2026, 11, 16), last30.getCurrentStartDate());
        assertEquals(LocalDate.of(2026, 12, 15), last30.getCurrentEndDate());
        assertEquals(LocalDate.of(2026, 10, 17), last30.getPreviousStartDate());
        assertEquals(LocalDate.of(2026, 11, 15), last30.getPreviousEndDate());
    }

    @Test
    void rejectsInvalidPeriodAndDefaultsMissingPeriod() {
        BusinessException error = assertThrows(BusinessException.class, () -> MmtHomePeriod.from("LAST_3_DAYS"));
        assertEquals(BaseErrorCode.PARAM.getCode(), error.getCode());
        assertEquals(MmtHomePeriod.TODAY, MmtHomePeriod.from(null));
        MmtHomePeriodReq req = new MmtHomePeriodReq();
        req.setPeriod(null);
        assertEquals(MmtHomePeriod.TODAY, req.resolvePeriod());
    }

    @Test
    void computesChangePercentWithZeroBaseAndAbsolutePrevious() {
        assertEquals(0, MmtHomeMetrics.changePercent(Money.ZERO, Money.ZERO).compareTo(BigDecimal.ZERO));
        assertNull(MmtHomeMetrics.changePercent(Money.of("10"), Money.ZERO));
        assertEquals(new BigDecimal("25.00"),
                MmtHomeMetrics.changePercent(Money.of("10"), Money.of("8")));
        assertNull(MmtHomeMetrics.changePercent(1, 0));
        assertEquals(new BigDecimal("50.00"), MmtHomeMetrics.changePercent(
                BigDecimal.valueOf(-50), BigDecimal.valueOf(-100)));
        assertEquals(0, MmtHomeMetrics.changePercent(0, 0).compareTo(BigDecimal.ZERO));
    }

    @Test
    void separatesCacheKeysByBlockPeriodScopeAndBusinessDate() {
        Environment environment = mock(Environment.class);
        when(environment.getProperty("spring.application.name")).thenReturn("mmt");
        MmtHomeScopeApi scopeApi = mock(MmtHomeScopeApi.class);
        MmtHomeStatDomain statDomain = mock(MmtHomeStatDomain.class);
        MmtHomeMonthTrendDomain monthTrendDomain = mock(MmtHomeMonthTrendDomain.class);
        MmtHomeRankDomain rankDomain = mock(MmtHomeRankDomain.class);
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L));
        scope.setChannelIds(Set.of(2L));
        when(scopeApi.currentScope()).thenReturn(scope);
        when(statDomain.overview(eq(scope), any())).thenReturn(new MmtHomeOverviewRes());
        when(monthTrendDomain.monthTrend(eq(scope), any())).thenReturn(new MmtHomeMonthTrendRes());
        when(rankDomain.goodsTop5(eq(scope), any())).thenReturn(List.of());
        when(rankDomain.storeTop5(eq(scope), any(), eq(1L))).thenReturn(List.of());
        MmtHomeServiceImpl service = new MmtHomeServiceImpl(environment, scopeApi, statDomain,
                monthTrendDomain, rankDomain);
        String signature = scope.signature();
        String prefix = "bi:mmt:home:v1:" + signature + ":";
        String businessDate = LocalDate.now().toString();
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
             MockedStatic<BiCache> cache = mockStatic(BiCache.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getClientOrNull).thenReturn(AccountEnum.Client.ADMIN);
            cache.when(() -> BiCache.getOrSet(anyString(), anyLong(), any()))
                    .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(2)).get());

            MmtHomePeriodReq todayReq = new MmtHomePeriodReq();
            service.overview(todayReq);
            MmtHomePeriodReq last7Req = new MmtHomePeriodReq();
            last7Req.setPeriod(MmtHomePeriod.LAST_7_DAYS.name());
            service.goodsTop5(last7Req);
            MmtHomePeriodReq last30Req = new MmtHomePeriodReq();
            last30Req.setPeriod(MmtHomePeriod.LAST_30_DAYS.name());
            service.storeTop5(last30Req);
            service.monthTrend();

            cache.verify(() -> BiCache.getOrSet(eq(prefix + "overview:TODAY:" + businessDate), eq(60L), any()));
            cache.verify(() -> BiCache.getOrSet(eq(prefix + "goods-top5:LAST_7_DAYS:" + businessDate), eq(60L), any()));
            cache.verify(() -> BiCache.getOrSet(eq(prefix + "store-top5:LAST_30_DAYS:" + businessDate + ":1"),
                    eq(60L), any()));
            cache.verify(() -> BiCache.getOrSet(eq(prefix + "month-trend:MONTH:" + businessDate), eq(60L), any()));
        }
    }
}
