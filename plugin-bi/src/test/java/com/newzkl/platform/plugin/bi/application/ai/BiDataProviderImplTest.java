package com.newzkl.platform.plugin.bi.application.ai;

import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest.Condition;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta.FieldMeta;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierWorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes.SupplierDailySalesItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes.TradeMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes.TrafficMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes.TrendPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("供应商 AI 宽表元数据与查询桥接")
class BiDataProviderImplTest {

    private static final Long SUPPLIER_ID = 11L;

    @Mock
    private ChannelStatDomain channelStatDomain;

    @Mock
    private AdminStatDomain adminStatDomain;

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private ChannelWalletApi channelWalletApi;

    @Mock
    private SupplierWorkbenchStatDomain supplierWorkbenchStatDomain;

    @Mock
    private SupplierCurrentValueApi supplierCurrentValueApi;

    private BiDataProviderImpl provider;

    @BeforeEach
    void setUp() {
        provider = new BiDataProviderImpl(channelStatDomain, adminStatDomain, statSumDomain, channelWalletApi,
                supplierWorkbenchStatDomain, supplierCurrentValueApi);
    }

    @Test
    @DisplayName("供应商身份返回 6 张工作台 AI 表")
    void shouldExposeSupplierWorkbenchMetas() {
        List<BiTableMeta> metas = provider.getTableMetas(AccountEnum.Identity.SUPPLIER);

        assertEquals(List.of("supplier_home", "supplier_current", "supplier_todo", "supplier_goods_sales",
                        "supplier_daily_sales", "supplier_settle_trend"),
                metas.stream().map(BiTableMeta::getClassName).toList());
        assertTrue(metas.stream().allMatch(meta -> "SUPPLIER".equals(meta.getIdentity())));
        assertTrue(metas.stream().allMatch(meta -> hasField(meta.getRequiredConditions(), "accountId")));
        assertTrue(hasField(metricFields(metas, "supplier_home"), "currentPayAmount"));
        assertTrue(hasField(metricFields(metas, "supplier_home"), "previousVisitorCount"));
        assertTrue(hasField(metricFields(metas, "supplier_goods_sales"), "salesCount"));
        assertTrue(hasField(metricFields(metas, "supplier_daily_sales"), "avgOrderAmount"));
        assertTrue(hasField(metricFields(metas, "supplier_settle_trend"), "supplyOrderCount"));
        assertTrue(hasField(windowFields(metas, "supplier_goods_sales"), "spuName"));
    }

    @Test
    @DisplayName("总览按 period 条件查询并映射本周期/上周期指标")
    void shouldQueryOverviewWithRequestedPeriod() {
        SupplierWorkbenchOverviewRes res = new SupplierWorkbenchOverviewRes();
        res.setCurrentTrade(trade(Money.of(150000L), 12, 5, Money.of(20000L), 2, "41.67"));
        res.setPreviousTrade(trade(Money.of(100000L), 10, 4, Money.ZERO, 0, "33.33"));
        TrafficMetrics currentTraffic = new TrafficMetrics();
        currentTraffic.setVisitorCount(12);
        res.setCurrentTraffic(currentTraffic);
        TrafficMetrics previousTraffic = new TrafficMetrics();
        previousTraffic.setVisitorCount(12);
        res.setPreviousTraffic(previousTraffic);
        when(supplierWorkbenchStatDomain.overview(SUPPLIER_ID, SupplierOverviewPeriod.LAST_7_DAYS)).thenReturn(res);

        Map<String, Object> row = provider.assembleAndQuery("supplier_home", AccountEnum.Identity.SUPPLIER,
                SUPPLIER_ID, request("supplier_home", condition("period", "LAST_7_DAYS"))).getFirst();

        assertEquals(Money.of(150000L).getAmount(), row.get("currentPayAmount"));
        assertEquals(12, row.get("currentPayOrderCount"));
        assertEquals(5, row.get("currentBuyerCount"));
        assertEquals(Money.of(20000L).getAmount(), row.get("currentRefundAmount"));
        assertEquals(2, row.get("currentRefundOrderCount"));
        assertEquals(new BigDecimal("41.67"), row.get("currentPayConversionRate"));
        assertEquals(12, row.get("currentVisitorCount"));
        assertEquals(Money.of(100000L).getAmount(), row.get("previousPayAmount"));
        assertEquals(10, row.get("previousPayOrderCount"));
        assertEquals(12, row.get("previousVisitorCount"));
    }

    @Test
    @DisplayName("当前值与待办按账号查询并映射字段")
    void shouldQueryCurrentAndTodo() {
        SupplierWorkbenchCurrentRes current = new SupplierWorkbenchCurrentRes();
        current.setOnShelfSkuCount(23);
        current.setPendingAuditSkuCount(5);
        current.setDistributedMarketCount(3);
        current.setCoveredChannelCount(8);
        current.setDepositAmount(Money.of(100000L));
        current.setSeatUsed(10);
        current.setSeatTotal(50);
        when(supplierWorkbenchStatDomain.currentMetrics(SUPPLIER_ID)).thenReturn(current);

        Map<String, Object> currentRow = provider.assembleAndQuery("supplier_current",
                AccountEnum.Identity.SUPPLIER, SUPPLIER_ID, request("supplier_current")).getFirst();
        assertEquals(23, currentRow.get("onShelfSkuCount"));
        assertEquals(5, currentRow.get("pendingAuditSkuCount"));
        assertEquals(3, currentRow.get("distributedMarketCount"));
        assertEquals(8, currentRow.get("coveredChannelCount"));
        assertEquals(Money.of(100000L).getAmount(), currentRow.get("depositAmount"));
        assertEquals(10, currentRow.get("seatUsed"));
        assertEquals(50, currentRow.get("seatTotal"));

        SupplierTodoCountInfo todo = new SupplierTodoCountInfo();
        todo.setOperationTodoCount(2);
        todo.setPendingViolationCount(1);
        todo.setWaitDeliveryCount(9);
        todo.setNearTimeoutCount(3);
        todo.setPendingAfterSaleCount(4);
        todo.setLowStockCount(6);
        todo.setSoldOutCount(7);
        when(supplierCurrentValueApi.todo(SUPPLIER_ID)).thenReturn(todo);

        Map<String, Object> todoRow = provider.assembleAndQuery("supplier_todo",
                AccountEnum.Identity.SUPPLIER, SUPPLIER_ID, request("supplier_todo")).getFirst();
        assertEquals(2, todoRow.get("operationTodoCount"));
        assertEquals(1, todoRow.get("pendingViolationCount"));
        assertEquals(9, todoRow.get("waitDeliveryCount"));
        assertEquals(3, todoRow.get("nearTimeoutCount"));
        assertEquals(4, todoRow.get("pendingAfterSaleCount"));
        assertEquals(6, todoRow.get("lowStockCount"));
        assertEquals(7, todoRow.get("soldOutCount"));
    }

    @Test
    @DisplayName("商品 TOP 与每日销售按周期/天数查询")
    void shouldQueryGoodsSalesAndDailySales() {
        SupplierGoodsSalesTopItemRes item = new SupplierGoodsSalesTopItemRes();
        item.setRank(1);
        item.setSpuId(8001L);
        item.setSpuName("云溪红颜草莓");
        item.setSalesQty(new BigDecimal("8"));
        item.setOrderCount(6);
        item.setSalesAmount(Money.of(30000L));
        item.setRatio(new BigDecimal("40.00"));
        when(supplierWorkbenchStatDomain.goodsSalesTop(SUPPLIER_ID, 30)).thenReturn(List.of(item));

        Map<String, Object> goodsRow = provider.assembleAndQuery("supplier_goods_sales",
                AccountEnum.Identity.SUPPLIER, SUPPLIER_ID, request("supplier_goods_sales",
                        condition("period", "LAST_30_DAYS"))).getFirst();
        assertEquals(8001L, goodsRow.get("spuId"));
        assertEquals("云溪红颜草莓", goodsRow.get("spuName"));
        assertEquals(new BigDecimal("8"), goodsRow.get("salesCount"));
        assertEquals(6, goodsRow.get("orderCount"));
        assertEquals(Money.of(30000L).getAmount(), goodsRow.get("salesAmount"));
        assertEquals(new BigDecimal("40.00"), goodsRow.get("ratio"));

        SupplierDailySalesRes dailyRes = new SupplierDailySalesRes();
        SupplierDailySalesItemRes daily = new SupplierDailySalesItemRes();
        daily.setDate("2026-11-05");
        daily.setSalesQty(new BigDecimal("3"));
        daily.setSalesAmount(Money.of(12000L));
        daily.setOrderCount(0);
        daily.setSpuCount(2);
        daily.setBrandCount(1);
        dailyRes.setTotal(1L);
        dailyRes.setList(List.of(daily));
        when(supplierWorkbenchStatDomain.dailySales(SUPPLIER_ID, 30, 1, 30)).thenReturn(dailyRes);

        List<Map<String, Object>> dailyRows = provider.assembleAndQuery("supplier_daily_sales",
                AccountEnum.Identity.SUPPLIER, SUPPLIER_ID, request("supplier_daily_sales",
                        condition("days", 30)));
        assertEquals(1, dailyRows.size());
        Map<String, Object> dailyRow = dailyRows.getFirst();
        assertEquals("2026-11-05", dailyRow.get("date"));
        assertEquals(new BigDecimal("3"), dailyRow.get("salesQty"));
        assertEquals(Money.of(12000L).getAmount(), dailyRow.get("salesAmount"));
        assertNull(dailyRow.get("avgOrderAmount"));
        assertEquals(0, dailyRow.get("orderCount"));
        assertEquals(2, dailyRow.get("spuCount"));
        assertEquals(1, dailyRow.get("brandCount"));
    }

    @Test
    @DisplayName("结算供货趋势按日期合并两组序列")
    void shouldQuerySettlementTrend() {
        SupplierWorkbenchTrendRes res = new SupplierWorkbenchTrendRes();
        res.getSettlement().setCurrentMonth(List.of(trendPoint("2026-11-04", Money.of(10000L)),
                trendPoint("2026-11-05", Money.of(20000L))));
        res.getSupplyOrder().setCurrentMonth(List.of(trendPoint("2026-11-04", 3),
                trendPoint("2026-11-05", 0)));
        when(supplierWorkbenchStatDomain.trend(SUPPLIER_ID)).thenReturn(res);

        List<Map<String, Object>> rows = provider.assembleAndQuery("supplier_settle_trend",
                AccountEnum.Identity.SUPPLIER, SUPPLIER_ID, request("supplier_settle_trend"));

        assertEquals(2, rows.size());
        assertEquals("2026-11-04", rows.get(0).get("date"));
        assertEquals(Money.of(10000L).getAmount(), rows.get(0).get("settlementAmount"));
        assertEquals(3, rows.get(0).get("supplyOrderCount"));
        assertEquals(0, rows.get(1).get("supplyOrderCount"));
    }

    @Test
    @DisplayName("账号缺失时不查询其他供应商数据")
    void shouldFailClosedWhenAccountMissing() {
        when(supplierWorkbenchStatDomain.overview(null, SupplierOverviewPeriod.TODAY))
                .thenReturn(new SupplierWorkbenchOverviewRes());
        when(supplierWorkbenchStatDomain.goodsSalesTop(null, 7)).thenReturn(List.of());

        Map<String, Object> homeRow = provider.assembleAndQuery("supplier_home",
                AccountEnum.Identity.SUPPLIER, null, request("supplier_home")).getFirst();
        assertEquals(0, homeRow.get("currentPayOrderCount"));
        assertEquals(0, homeRow.get("currentVisitorCount"));
        assertEquals(0, provider.assembleAndQuery("supplier_goods_sales", AccountEnum.Identity.SUPPLIER,
                null, request("supplier_goods_sales")).size());
    }

    private static TradeMetrics trade(Money payAmount, int payOrderCount, int buyerCount, Money refundAmount,
                                      int refundOrderCount, String conversionRate) {
        TradeMetrics metrics = new TradeMetrics();
        metrics.setPayAmount(payAmount);
        metrics.setPayOrderCount(payOrderCount);
        metrics.setBuyerCount(buyerCount);
        metrics.setRefundAmount(refundAmount);
        metrics.setRefundOrderCount(refundOrderCount);
        metrics.setPayConversionRate(new BigDecimal(conversionRate));
        return metrics;
    }

    private static TrendPoint trendPoint(String date, Money amount) {
        TrendPoint point = new TrendPoint();
        point.setDate(date);
        point.setAmount(amount);
        return point;
    }

    private static TrendPoint trendPoint(String date, int count) {
        TrendPoint point = new TrendPoint();
        point.setDate(date);
        point.setCount(count);
        return point;
    }

    private static BiQueryRequest request(String className, Condition... conditions) {
        return new BiQueryRequest(className, List.of(), List.of(conditions), List.of(), List.of(), null, null, null);
    }

    private static Condition condition(String field, Object value) {
        return new Condition(field, "eq", value);
    }

    private static boolean hasField(List<FieldMeta> fields, String name) {
        return fields.stream().anyMatch(field -> name.equals(field.getName()));
    }

    private static List<FieldMeta> metricFields(List<BiTableMeta> metas, String className) {
        return metas.stream().filter(meta -> className.equals(meta.getClassName()))
                .findFirst().orElseThrow().getMetricFields();
    }

    private static List<FieldMeta> windowFields(List<BiTableMeta> metas, String className) {
        return metas.stream().filter(meta -> className.equals(meta.getClassName()))
                .findFirst().orElseThrow().getWindowFields();
    }
}
