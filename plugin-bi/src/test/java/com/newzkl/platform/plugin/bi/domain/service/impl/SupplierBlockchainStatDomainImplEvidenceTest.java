package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceTypeItemRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code SupplierBlockchainStatDomainImpl#evidenceStatistics} 供应商存证数据统计测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 类型分布按当前供应商累计、数量降序、占比 2 位小数、
 * 空枚举下名称为空; 趋势固定 30 天、缺失补 0、日表查询带 user_id; 供应商账号为空时 fail-closed 且不查库。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商存证数据统计")
class SupplierBlockchainStatDomainImplEvidenceTest {

    private static final Long SUPPLIER_ID = 7L;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private StatDayRepository dayRepo;

    private SupplierBlockchainStatDomainImpl supplierBlockchainStatDomain;

    @BeforeEach
    void setUp() {
        supplierBlockchainStatDomain = new SupplierBlockchainStatDomainImpl(statSumDomain, dayRepo);
    }

    @Test
    @DisplayName("类型分布按当前供应商累计、数量降序、占比 2 位小数")
    void shouldAggregateTypeDistributionForSupplier() {
        BizCountMap typeMap = new BizCountMap();
        typeMap.add(Map.of("biz_type", 2, "evidence_count", 40));
        typeMap.add(Map.of("biz_type", 1, "evidence_count", 60));
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(typeMap);

        SupplierEvidenceDataStatRes res = supplierBlockchainStatDomain.evidenceStatistics(SUPPLIER_ID);

        assertEquals(2, res.getTypeDistribution().size());
        SupplierEvidenceTypeItemRes first = res.getTypeDistribution().get(0);
        assertEquals(BizType.GOODS_AUDIT, first.getType());
        assertEquals("商品审核通过", first.getTypeName());
        assertEquals(60L, first.getCount());
        assertEquals(new BigDecimal("60.00"), first.getRatio());
        assertEquals(BizType.ORDER_PAY, res.getTypeDistribution().get(1).getType());
        assertEquals(40L, res.getTypeDistribution().get(1).getCount());
        assertEquals(new BigDecimal("40.00"), res.getTypeDistribution().get(1).getRatio());
    }

    @Test
    @DisplayName("类型占比按当前供应商总数计算并四舍五入到 2 位小数")
    void shouldRoundTypeRatioToTwoDecimals() {
        BizCountMap typeMap = new BizCountMap();
        typeMap.add(Map.of("biz_type", 1, "evidence_count", 1));
        typeMap.add(Map.of("biz_type", 2, "evidence_count", 2));
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(typeMap);

        SupplierEvidenceDataStatRes res = supplierBlockchainStatDomain.evidenceStatistics(SUPPLIER_ID);

        assertEquals(BizType.ORDER_PAY, res.getTypeDistribution().get(0).getType());
        assertEquals(new BigDecimal("66.67"), res.getTypeDistribution().get(0).getRatio());
        assertEquals(new BigDecimal("33.33"), res.getTypeDistribution().get(1).getRatio());
    }

    @Test
    @DisplayName("趋势返回连续 30 天、缺失补 0、日表查询带 user_id")
    void shouldFillTrendToThirtyDaysWithSupplierFilter() {
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());

        LocalDate today = LocalDate.now();
        BizCountMap dayMap = new BizCountMap();
        dayMap.add(Map.of("biz_date", java.sql.Date.valueOf(today.minusDays(2)), "evidence_count", 3));
        dayMap.add(Map.of("biz_date", today.minusDays(5), "evidence_count", 2));
        when(dayRepo.sum(eq(SupplierEvidenceTypeDO.class), any(), any())).thenReturn(dayMap);

        BizCountMap todayMap = new BizCountMap();
        todayMap.add(Map.of("evidence_count", 7));
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TODAY), any())).thenReturn(todayMap);

        SupplierEvidenceDataStatRes res = supplierBlockchainStatDomain.evidenceStatistics(SUPPLIER_ID);

        assertEquals(30, res.getTrend().size());
        assertEquals(today.minusDays(29).format(DATE_FORMAT), res.getTrend().get(0).getDate());
        assertEquals(0L, res.getTrend().get(0).getCount());
        assertEquals(2L, res.getTrend().get(24).getCount());
        assertEquals(3L, res.getTrend().get(27).getCount());
        assertEquals(today.format(DATE_FORMAT), res.getTrend().get(29).getDate());
        assertEquals(7L, res.getTrend().get(29).getCount());

        ArgumentCaptor<AbstractWrapper> wrapperCaptor = ArgumentCaptor.forClass(AbstractWrapper.class);
        verify(dayRepo).sum(eq(SupplierEvidenceTypeDO.class), wrapperCaptor.capture(), any());
        assertTrue(wrapperCaptor.getValue().getSqlSegment().contains("user_id"));
    }

    @Test
    @DisplayName("无数据返回空分布与全零趋势")
    void shouldReturnEmptyDistributionAndZeroTrendWhenNoData() {
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(SupplierEvidenceTypeDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TODAY), any())).thenReturn(new BizCountMap());
        when(dayRepo.sum(eq(SupplierEvidenceTypeDO.class), any(), any())).thenReturn(new BizCountMap());

        SupplierEvidenceDataStatRes res = supplierBlockchainStatDomain.evidenceStatistics(SUPPLIER_ID);

        assertTrue(res.getTypeDistribution().isEmpty());
        assertEquals(30, res.getTrend().size());
        assertTrue(res.getTrend().stream().allMatch(item -> item.getCount() == 0L));
        assertEquals(LocalDate.now().format(DATE_FORMAT), res.getTrend().get(29).getDate());
    }

    @Test
    @DisplayName("供应商账号为空时 fail-closed 返回空分布与全零趋势且不查库")
    void shouldFailClosedWhenSupplierIdMissing() {
        SupplierEvidenceDataStatRes res = supplierBlockchainStatDomain.evidenceStatistics(null);

        assertTrue(res.getTypeDistribution().isEmpty());
        assertEquals(30, res.getTrend().size());
        assertTrue(res.getTrend().stream().allMatch(item -> item.getCount() == 0L));
        verifyNoInteractions(statSumDomain, dayRepo);
    }
}
