package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code SupplierBlockchainStatDomainImpl#overview} 供应商总览统计测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 三个范围均按传入供应商账号隔离取数;
 * 累计一次取存证/证书/核验三个计数; BigDecimal 按 long 读取; 无数据返回 0;
 * 供应商账号为空时 fail-closed 且不查库。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商存证链总览统计")
class SupplierBlockchainStatDomainImplOverviewTest {

    private static final Long SUPPLIER_ID = 7L;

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
    @DisplayName("按当前供应商账号取今日/昨日/累计并计算较昨日")
    void shouldAggregateOverviewBySupplier() {
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TODAY), any())).thenReturn(row("evidence_count", 100));
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(row("evidence_count", 80));
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(totalRow());

        SupplierEvidenceOverviewRes res = supplierBlockchainStatDomain.overview(SUPPLIER_ID);

        assertEquals(100L, res.getTodayEvidenceCount());
        assertEquals(80L, res.getYesterdayEvidenceCount());
        assertEquals(1000L, res.getTotalEvidenceCount());
        assertEquals(200L, res.getTotalCertCount());
        assertEquals(500L, res.getTotalVerifyCount());
        assertEquals(new BigDecimal("25.0"), res.getTodayEvidenceMom());
    }

    @Test
    @DisplayName("无数据时计数为 0 且较昨日为空")
    void shouldReturnZeroWhenNoData() {
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                any(BiStatRange.class), any())).thenReturn(new BizCountMap());

        SupplierEvidenceOverviewRes res = supplierBlockchainStatDomain.overview(SUPPLIER_ID);

        assertEquals(0L, res.getTodayEvidenceCount());
        assertEquals(0L, res.getYesterdayEvidenceCount());
        assertEquals(0L, res.getTotalEvidenceCount());
        assertEquals(0L, res.getTotalCertCount());
        assertEquals(0L, res.getTotalVerifyCount());
        assertNull(res.getTodayEvidenceMom());
    }

    @Test
    @DisplayName("合并后的 BigDecimal 计数按 long 读取不截断")
    void shouldReadDecimalCountAsLong() {
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TODAY), any())).thenReturn(row("evidence_count", new BigDecimal("3000000000")));
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(SupplierEvidenceOverviewDO.class), eq(SUPPLIER_ID),
                eq(BiStatRange.TOTAL), any())).thenReturn(row("evidence_count", new BigDecimal("3000000000")));

        SupplierEvidenceOverviewRes res = supplierBlockchainStatDomain.overview(SUPPLIER_ID);

        assertEquals(3_000_000_000L, res.getTodayEvidenceCount());
        assertEquals(3_000_000_000L, res.getTotalEvidenceCount());
    }

    @Test
    @DisplayName("供应商账号为空时 fail-closed 返回全零且不查库")
    void shouldFailClosedWhenSupplierIdMissing() {
        SupplierEvidenceOverviewRes res = supplierBlockchainStatDomain.overview(null);

        assertEquals(0L, res.getTotalEvidenceCount());
        assertEquals(0L, res.getTodayEvidenceCount());
        assertEquals(0L, res.getYesterdayEvidenceCount());
        assertEquals(0L, res.getTotalCertCount());
        assertEquals(0L, res.getTotalVerifyCount());
        assertNull(res.getTodayEvidenceMom());
        verifyNoInteractions(statSumDomain, dayRepo);
    }

    private BizCountMap row(String field, Object value) {
        BizCountMap map = new BizCountMap();
        map.add(Map.of(field, value));
        return map;
    }

    private BizCountMap totalRow() {
        BizCountMap map = new BizCountMap();
        map.add(Map.of("evidence_count", 1000, "cert_issue_count", 200, "verify_count", 500));
        return map;
    }
}
