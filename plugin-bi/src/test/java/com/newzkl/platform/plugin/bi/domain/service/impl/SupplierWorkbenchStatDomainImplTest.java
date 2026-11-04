package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("供应商工作台统计领域")
class SupplierWorkbenchStatDomainImplTest {

    private static final Long SUPPLIER_ID = 11L;

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private SupplierCurrentValueApi currentValueApi;

    @Mock
    private SupplierGoodsApi supplierGoodsApi;

    private SupplierWorkbenchStatDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SupplierWorkbenchStatDomainImpl(statSumDomain, currentValueApi, supplierGoodsApi);
    }

    @Test
    @DisplayName("账号缺失 fail-closed 返回空结构")
    void shouldFailClosedWhenSupplierMissing() {
        SupplierWorkbenchOverviewRes res = domain.overview(null);
        assertEquals(0, res.getTodayTrade().getPayOrderCount());
        assertNull(res.getTradeRatios().getPayAmountRatio());
        SupplierWorkbenchCurrentRes current = domain.currentMetrics(null);
        assertEquals(0, current.getOnShelfSkuCount());
        assertTrue(domain.goodsSalesTop(null, 7).isEmpty());
        assertEquals(0L, domain.dailySales(null, 7, 1, 10).getTotal());
    }

    @Test
    @DisplayName("总览今日/昨日交易与流量按账号聚合并计算环比")
    void shouldAssembleOverview() {
        when(statSumDomain.sum(eq(TradeDO.class), anyMap(), eq(BiStatRange.TODAY), any()))
                .thenReturn(map(Map.of("pay_amount", Money.of(100000L), "pay_order_count", 10)));
        when(statSumDomain.sum(eq(TradeDO.class), anyMap(), eq(BiStatRange.YESTERDAY), any()))
                .thenReturn(map(Map.of("pay_amount", Money.of(80000L), "pay_order_count", 8)));
        when(statSumDomain.sum(eq(UvDO.class), anyMap(), eq(BiStatRange.TODAY), any()))
                .thenReturn(map(Map.of("uv_count", 9)));
        when(statSumDomain.sum(eq(UvDO.class), anyMap(), eq(BiStatRange.YESTERDAY), any()))
                .thenReturn(map(Map.of("uv_count", 8)));

        SupplierWorkbenchOverviewRes res = domain.overview(SUPPLIER_ID);

        assertEquals(Money.of(100000L), res.getTodayTrade().getPayAmount());
        assertEquals(10, res.getTodayTrade().getPayOrderCount());
        assertEquals(Money.of(80000L), res.getYesterdayTrade().getPayAmount());
        assertEquals(new BigDecimal("25.0"), res.getTradeRatios().getPayAmountRatio());
    }

    @Test
    @DisplayName("当前值独立返回在架、待审核、市场、渠道、保证金与席位")
    void shouldAssembleCurrentMetrics() {
        SupplierCurrentValueInfo current = new SupplierCurrentValueInfo();
        current.setOnShelfSkuCount(23);
        current.setPendingAuditSkuCount(5);
        current.setDistributedMarketCount(5);
        current.setCoveredChannelCount(123);
        current.setDepositAmount(Money.of(100000L));
        current.setSeatUsed(10);
        current.setSeatTotal(50);
        when(currentValueApi.current(SUPPLIER_ID)).thenReturn(current);

        SupplierWorkbenchCurrentRes res = domain.currentMetrics(SUPPLIER_ID);

        assertEquals(23, res.getOnShelfSkuCount());
        assertEquals(5, res.getPendingAuditSkuCount());
        assertEquals(5, res.getDistributedMarketCount());
        assertEquals(123, res.getCoveredChannelCount());
        assertEquals(Money.of(100000L), res.getDepositAmount());
        assertEquals(10, res.getSeatUsed());
        assertEquals(50, res.getSeatTotal());
    }

    @Test
    @DisplayName("每日销售按日合并商品与交易并补 0 分页")
    void shouldAssembleDailySales() {
        String date = LocalDate.now().minusDays(1).toString();
        when(statSumDomain.sum(eq(GoodsSalesDO.class), anyMap(), any(), any(), any()))
                .thenReturn(map(Map.of(
                        "stat_date", date,
                        "sale_qty", new BigDecimal("2"),
                        "sale_amount", 10000L,
                        "spu_count", 1,
                        "brand_count", 1
                )));
        when(statSumDomain.sum(eq(TradeDO.class), anyMap(), any(), any(), any()))
                .thenReturn(map(Map.of("stat_date", date, "pay_order_count", 1)));

        SupplierDailySalesRes res = domain.dailySales(SUPPLIER_ID, 7, 1, 10);

        assertEquals(7L, res.getTotal());
        assertEquals(7, res.getList().size());
        SupplierDailySalesRes.SupplierDailySalesItemRes first = res.getList().stream()
                .filter(item -> date.equals(item.getDate()))
                .findFirst().orElseThrow();
        assertEquals(Money.of(10000L), first.getSalesAmount());
        assertEquals(1, first.getOrderCount());
        assertEquals(Money.of(10000L), first.getAvgOrderAmount());
    }

    @Test
    @DisplayName("TOP5 按销量降序并计算占比")
    void shouldAssembleTop5() {
        BizCountMap map = new BizCountMap();
        map.add(Map.of("spu_id", 1L, "sale_qty", new BigDecimal("100"), "sale_amount", 10000L, "order_count", 2));
        map.add(Map.of("spu_id", 2L, "sale_qty", new BigDecimal("50"), "sale_amount", 5000L, "order_count", 1));
        when(statSumDomain.sum(eq(GoodsSalesDO.class), anyMap(), any(), any(), any())).thenReturn(map);
        SupplierSpuBrief brief = new SupplierSpuBrief();
        brief.setSpuName("商品A");
        brief.setSpuImg("img");
        when(supplierGoodsApi.spuBriefs(any())).thenReturn(Map.of(1L, brief));

        List<SupplierGoodsSalesTopItemRes> list = domain.goodsSalesTop(SUPPLIER_ID, 7);

        assertEquals(2, list.size());
        assertEquals(1, list.getFirst().getRank());
        assertEquals("商品A", list.getFirst().getSpuName());
        assertEquals(new BigDecimal("66.67"), list.getFirst().getRatio());
    }

    @Test
    @DisplayName("趋势返回连续日期并计算同期环比")
    void shouldAssembleTrend() {
        when(statSumDomain.sum(eq(SettlementDO.class), eq(SUPPLIER_ID), any(), any(), any()))
                .thenReturn(map(Map.of("stat_date", LocalDateTime.now().toLocalDate().withDayOfMonth(1).toString(),
                        "settle_amount", 20000L)));
        when(statSumDomain.sum(eq(TradeDO.class),
                eq(Map.of("user_id", SUPPLIER_ID, "event_type", "SUPPLIER_TRADE_DELIVER")),
                any(), any(), any()))
                .thenReturn(map(Map.of("stat_date", LocalDateTime.now().toLocalDate().withDayOfMonth(1).toString(),
                        "order_count", 20)));

        var trend = domain.trend(SUPPLIER_ID);
        assertTrue(trend.getSettlement().getCurrentMonth().size() >= 1);
        assertEquals(20L, trend.getSupplyOrder().getCurrentCount());
    }

    private BizCountMap map(Map<String, Object> row) {
        BizCountMap map = new BizCountMap();
        map.add(row);
        return map;
    }
}
