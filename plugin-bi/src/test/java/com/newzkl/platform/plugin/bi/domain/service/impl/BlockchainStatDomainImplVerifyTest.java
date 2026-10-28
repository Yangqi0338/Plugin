package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyChannelItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainStatDomainImpl#verifyStatistics} 核验查询统计测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 今日按结果分组、昨日总数、累计按渠道+结果分组;
 * 通过率分母为 0 时返回 0.00; 渠道分布按渠道码升序、占比 2 位小数; 无数据返回零值。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证链核验查询统计")
class BlockchainStatDomainImplVerifyTest {

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private StatDayRepository dayRepo;

    private BlockchainStatDomainImpl blockchainStatDomain;

    @BeforeEach
    void setUp() {
        blockchainStatDomain = new BlockchainStatDomainImpl(statSumDomain, dayRepo);
    }

    @Test
    @DisplayName("今日/昨日核验、通过率、异常拦截与渠道分布")
    void shouldAggregateVerifyStatistics() {
        BizCountMap todayMap = new BizCountMap();
        todayMap.add(Map.of("verify_result", 1, "verify_count", 99));
        todayMap.add(Map.of("verify_result", 2, "verify_count", 1));
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(todayMap);

        BizCountMap yesterdayMap = new BizCountMap();
        yesterdayMap.add(Map.of("verify_count", 80));
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(yesterdayMap);

        BizCountMap totalMap = new BizCountMap();
        totalMap.add(Map.of("verify_channel", 1, "verify_result", 1, "verify_count", 60));
        totalMap.add(Map.of("verify_channel", 2, "verify_result", 1, "verify_count", 39));
        totalMap.add(Map.of("verify_channel", 2, "verify_result", 2, "verify_count", 1));
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(totalMap);

        VerifyQueryStatRes res = blockchainStatDomain.verifyStatistics();

        assertEquals(100L, res.getTodayVerifyCount());
        assertEquals(80L, res.getYesterdayVerifyCount());
        assertEquals(new BigDecimal("25.0"), res.getTodayVerifyMom());
        assertEquals(new BigDecimal("99.00"), res.getTodayPassRate());
        assertEquals(1L, res.getTodayBlockedCount());
        assertEquals(new BigDecimal("99.00"), res.getTotalPassRate());
        assertEquals(1L, res.getTotalBlockedCount());

        assertEquals(2, res.getChannelDistribution().size());
        VerifyChannelItemRes first = res.getChannelDistribution().get(0);
        assertEquals(1, first.getChannel());
        assertEquals("消费者扫码", first.getChannelName());
        assertEquals(60L, first.getCount());
        assertEquals(new BigDecimal("60.00"), first.getRatio());
        VerifyChannelItemRes second = res.getChannelDistribution().get(1);
        assertEquals(2, second.getChannel());
        assertEquals("供应商核验", second.getChannelName());
        assertEquals(40L, second.getCount());
        assertEquals(new BigDecimal("40.00"), second.getRatio());

        ArgumentCaptor<QuerySupport> queryCaptor = ArgumentCaptor.forClass(QuerySupport.class);
        verify(statSumDomain).sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), queryCaptor.capture());
        assertTrue(queryCaptor.getValue().getField().contains("verify_channel"));
        assertTrue(queryCaptor.getValue().getField().contains("verify_result"));
    }

    @Test
    @DisplayName("累计通过率与异常拦截")
    void shouldAggregateTotalPassRateAndBlockedCount() {
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(new BizCountMap());

        BizCountMap totalMap = new BizCountMap();
        totalMap.add(Map.of("verify_channel", 1, "verify_result", 1, "verify_count", 990));
        totalMap.add(Map.of("verify_channel", 3, "verify_result", 2, "verify_count", 10));
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(totalMap);

        VerifyQueryStatRes res = blockchainStatDomain.verifyStatistics();

        assertEquals(new BigDecimal("99.00"), res.getTotalPassRate());
        assertEquals(10L, res.getTotalBlockedCount());
        assertEquals(new BigDecimal("0.00"), res.getTodayPassRate());
    }

    @Test
    @DisplayName("无数据时返回零值、0.00 与空渠道列表")
    void shouldReturnZeroWhenNoData() {
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(EvidenceVerifyDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());

        VerifyQueryStatRes res = blockchainStatDomain.verifyStatistics();

        assertEquals(0L, res.getTodayVerifyCount());
        assertEquals(0L, res.getYesterdayVerifyCount());
        assertNull(res.getTodayVerifyMom());
        assertEquals(new BigDecimal("0.00"), res.getTodayPassRate());
        assertEquals(new BigDecimal("0.00"), res.getTotalPassRate());
        assertEquals(0L, res.getTodayBlockedCount());
        assertEquals(0L, res.getTotalBlockedCount());
        assertTrue(res.getChannelDistribution().isEmpty());
    }
}
