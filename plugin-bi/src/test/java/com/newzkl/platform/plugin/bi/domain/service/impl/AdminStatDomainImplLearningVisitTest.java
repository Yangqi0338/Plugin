package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitPvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitUvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitTrendItemRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("学习中心访问统计(Admin)")
class AdminStatDomainImplLearningVisitTest {

    @Mock
    private StatRealtimeRepository realtimeRepo;

    @Mock
    private StatDayRepository dayRepo;

    @Mock
    private BiStatSumDomain biStatSumDomain;

    @Mock
    private AiModelConfigApi modelConfigApi;

    private AdminStatDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new AdminStatDomainImpl(realtimeRepo, dayRepo, biStatSumDomain, modelConfigApi);
    }

    private BizCountMap countMap(String key, long value) {
        BizCountMap map = new BizCountMap();
        map.add(Map.of(key, value));
        return map;
    }

    @Test
    @DisplayName("今日概况: PV 取实时表 SUM, UV 取实时表按账号去重")
    void overviewShouldSumPvAndDistinctUv() {
        when(biStatSumDomain.sum(eq(LearningVisitPvDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TODAY),
                any(QuerySupport.class))).thenReturn(countMap("pv_count", 12L));
        when(biStatSumDomain.sum(eq(LearningVisitUvDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TODAY),
                any(QuerySupport.class))).thenReturn(countMap("uv_count", 5L));

        LearningVisitOverviewRes res = domain.learningVisitOverview();

        assertEquals(12L, res.getPv());
        assertEquals(5L, res.getUv());
    }

    @Test
    @DisplayName("今日概况无数据返回 0 而非 null")
    void overviewShouldReturnZeroWhenNoData() {
        when(biStatSumDomain.sum(eq(LearningVisitPvDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TODAY),
                any(QuerySupport.class))).thenReturn(null);
        when(biStatSumDomain.sum(eq(LearningVisitUvDO.class), ArgumentMatchers.<Long>isNull(), eq(BiStatRange.TODAY),
                any(QuerySupport.class))).thenReturn(null);

        LearningVisitOverviewRes res = domain.learningVisitOverview();

        assertEquals(0L, res.getPv());
        assertEquals(0L, res.getUv());
    }

    @Test
    @DisplayName("趋势: 历史日走日表, 今天走实时表, 无数据日期补 0")
    void trendShouldRouteByDayAndZeroFill() {
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        when(dayRepo.sum(eq(LearningVisitPvDO.class), any(AbstractWrapper.class), any(QuerySupport.class)))
                .thenReturn(countMap("pv_count", 7L));
        when(dayRepo.sum(eq(LearningVisitUvDO.class), any(AbstractWrapper.class), any(QuerySupport.class)))
                .thenReturn(null);
        when(realtimeRepo.sum(eq(LearningVisitPvDO.class), any(LambdaQueryWrapper.class), any(QuerySupport.class)))
                .thenReturn(countMap("pv_count", 3L));
        when(realtimeRepo.sum(eq(LearningVisitUvDO.class), any(LambdaQueryWrapper.class), any(QuerySupport.class)))
                .thenReturn(countMap("uv_count", 2L));

        List<LearningVisitTrendItemRes> list = domain.learningVisitTrend(yesterday, today);

        assertEquals(2, list.size());
        assertEquals(yesterday.toString(), list.get(0).getDate());
        assertEquals(7L, list.get(0).getPv());
        assertEquals(0L, list.get(0).getUv());
        assertEquals(today.toString(), list.get(1).getDate());
        assertEquals(3L, list.get(1).getPv());
        assertEquals(2L, list.get(1).getUv());
        verify(dayRepo, times(1)).sum(eq(LearningVisitPvDO.class), any(AbstractWrapper.class), any(QuerySupport.class));
        verify(dayRepo, times(1)).sum(eq(LearningVisitUvDO.class), any(AbstractWrapper.class), any(QuerySupport.class));
    }
}
