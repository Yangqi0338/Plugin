package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * {@code BlockchainStatDomainImpl#overview} 总览统计测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring。锁定: 今日/昨日/累计三个范围取数;
 * 累计一次取存证/证书/核验三个计数; 合并后的 BigDecimal 按 long 读取;
 * 无数据返回 0, 昨日为 0 时较昨日为空。</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证链总览统计")
class BlockchainStatDomainImplOverviewTest {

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
    @DisplayName("今日/昨日/累计三个范围取数并计算较昨日")
    void shouldAggregateOverviewByRanges() {
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(row("evidence_count", 100));
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(row("evidence_count", 80));
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(totalRow());

        BlockchainOverviewRes res = blockchainStatDomain.overview();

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
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                any(BiStatRange.class), any())).thenReturn(new BizCountMap());

        BlockchainOverviewRes res = blockchainStatDomain.overview();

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
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(row("evidence_count", new BigDecimal("3000000000")));
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(new BizCountMap());
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(row("evidence_count", new BigDecimal("3000000000")));

        BlockchainOverviewRes res = blockchainStatDomain.overview();

        assertEquals(3_000_000_000L, res.getTodayEvidenceCount());
        assertEquals(3_000_000_000L, res.getTotalEvidenceCount());
    }

    @Test
    @DisplayName("昨日为 0 时较昨日为空")
    void shouldReturnNullMomWhenYesterdayZero() {
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TODAY), any())).thenReturn(row("evidence_count", 10));
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.YESTERDAY), any())).thenReturn(row("evidence_count", 0));
        when(statSumDomain.sum(eq(BlockchainOverviewDO.class), ArgumentMatchers.<Long>isNull(),
                eq(BiStatRange.TOTAL), any())).thenReturn(new BizCountMap());

        BlockchainOverviewRes res = blockchainStatDomain.overview();

        assertEquals(10L, res.getTodayEvidenceCount());
        assertNull(res.getTodayEvidenceMom());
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
