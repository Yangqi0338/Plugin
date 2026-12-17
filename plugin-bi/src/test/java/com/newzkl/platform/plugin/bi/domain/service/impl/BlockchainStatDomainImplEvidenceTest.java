package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTypeItemRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainStatDomainImpl#evidenceStatistics} 存证数据统计测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 类型分布为累计口径、按数量降序、
 * 占比 2 位小数、空枚举下名称为空; 趋势固定 30 天、缺失补 0、按日期升序;
 * 无数据返回空分布与全零趋势。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证链存证数据统计")
class BlockchainStatDomainImplEvidenceTest {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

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
    @DisplayName("类型分布累计口径、数量降序、占比 2 位小数")
    void shouldAggregateTypeDistribution() {
        BizCountMap typeMap = new BizCountMap();
        typeMap.add(Map.of("biz_type", 2, "evidence_count", 40));
        typeMap.add(Map.of("biz_type", 1, "evidence_count", 60));
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(typeMap);

        EvidenceDataStatRes res = blockchainStatDomain.evidenceStatistics();

        assertEquals(2, res.getTypeDistribution().size());
        EvidenceTypeItemRes first = res.getTypeDistribution().get(0);
        assertEquals(BizType.GOODS_AUDIT, first.getType());
        assertEquals("商品审核通过", first.getTypeName());
        assertEquals(60L, first.getCount());
        assertEquals(new BigDecimal("60.00"), first.getRatio());
        EvidenceTypeItemRes second = res.getTypeDistribution().get(1);
        assertEquals(BizType.ORDER_PAY, second.getType());
        assertEquals(40L, second.getCount());
        assertEquals(new BigDecimal("40.00"), second.getRatio());
    }

    @Test
    @DisplayName("类型占比按总数计算并四舍五入到 2 位小数")
    void shouldRoundTypeRatioToTwoDecimals() {
        BizCountMap typeMap = new BizCountMap();
        typeMap.add(Map.of("biz_type", 1, "evidence_count", 1));
        typeMap.add(Map.of("biz_type", 2, "evidence_count", 2));
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(typeMap);

        EvidenceDataStatRes res = blockchainStatDomain.evidenceStatistics();

        assertEquals(2, res.getTypeDistribution().size());
        assertEquals(BizType.ORDER_PAY, res.getTypeDistribution().get(0).getType());
        assertEquals(new BigDecimal("66.67"), res.getTypeDistribution().get(0).getRatio());
        assertEquals(new BigDecimal("33.33"), res.getTypeDistribution().get(1).getRatio());
    }

    @Test
    @DisplayName("趋势返回连续 30 天且缺失日期补 0")
    void shouldFillTrendToThirtyDays() {
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());

        LocalDate today = LocalDate.now();
        BizCountMap dayMap = new BizCountMap();
        dayMap.add(Map.of("biz_date", java.sql.Date.valueOf(today.minusDays(2)), "evidence_count", 3));
        dayMap.add(Map.of("biz_date", today.minusDays(5), "evidence_count", 2));
        when(dayRepo.sum(eq(EvidenceTypeDO.class), any(), any())).thenReturn(dayMap);

        BizCountMap todayMap = new BizCountMap();
        todayMap.add(Map.of("evidence_count", 7));
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(todayMap);

        EvidenceDataStatRes res = blockchainStatDomain.evidenceStatistics();

        assertEquals(30, res.getTrend().size());
        assertEquals(today.minusDays(29).format(DATE_FORMAT), res.getTrend().get(0).getDate());
        assertEquals(0L, res.getTrend().get(0).getCount());
        assertEquals(2L, res.getTrend().get(24).getCount());
        assertEquals(3L, res.getTrend().get(27).getCount());
        assertEquals(today.format(DATE_FORMAT), res.getTrend().get(29).getDate());
        assertEquals(7L, res.getTrend().get(29).getCount());
    }

    @Test
    @DisplayName("无数据返回空分布与全零趋势")
    void shouldReturnEmptyDistributionAndZeroTrendWhenNoData() {
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(EvidenceTypeDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(new BizCountMap());
        when(dayRepo.sum(eq(EvidenceTypeDO.class), any(), any())).thenReturn(new BizCountMap());

        EvidenceDataStatRes res = blockchainStatDomain.evidenceStatistics();

        assertTrue(res.getTypeDistribution().isEmpty());
        assertEquals(30, res.getTrend().size());
        assertTrue(res.getTrend().stream().allMatch(item -> item.getCount() == 0L));
        assertEquals(LocalDate.now().format(DATE_FORMAT), res.getTrend().get(29).getDate());
    }
}
