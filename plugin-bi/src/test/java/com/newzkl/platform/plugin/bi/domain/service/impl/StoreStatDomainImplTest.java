package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.ChannelDatasetRecordRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.dto.ChannelDatasetStatsDTO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code StoreStatDomainImpl} 门店级指标推导测试
 *
 * <p>锁定: 新客首单日判定、复购阈值判定、趋势补 0 连续、门店级 S1 豁免过滤</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店端统计领域")
class StoreStatDomainImplTest {

    private static final Long STORE_ID = 66L;

    private static final Long USER_ID = 88L;

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private ChannelDatasetRecordRepository datasetRecordRepository;

    private StoreStatDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new StoreStatDomainImpl(statSumDomain, datasetRecordRepository);
    }

    private static BizCountMap mapOf(Map<String, Object>... rows) {
        BizCountMap map = new BizCountMap();
        for (Map<String, Object> row : rows) {
            map.add(row);
        }
        return map;
    }

    private void stubSumByQueryContent(BizCountMap payMap, BizCountMap refundMap, BizCountMap totalUvMap,
                                       BizCountMap windowUvMap, BizCountMap firstBuyMap, BizCountMap repeatMap) {
        when(statSumDomain.sumAcrossTables(any(), anyMap(), any(), any(), any())).thenAnswer(invocation -> {
            Class<?> entity = invocation.getArgument(0);
            DateTime start = invocation.getArgument(2);
            QuerySupport query = invocation.getArgument(4);
            List<String> fields = query == null ? List.of() : query.getField();
            String sql = String.join("|", fields);
            if (entity == TradeDO.class && sql.contains("pay_amount")) {
                return payMap;
            }
            if (entity == TradeDO.class && sql.contains("refund_amount")) {
                return refundMap;
            }
            if (entity == UvDO.class && sql.contains("COUNT(DISTINCT fact_id)")) {
                return repeatMap;
            }
            if (entity == UvDO.class && sql.contains("MIN(stat_date)")) {
                return firstBuyMap;
            }
            if (entity == UvDO.class && sql.contains("COUNT(DISTINCT object_id)")) {
                // 全历史口径(区间开始为空) = 会员数; 区间口径 = 有效购买人数
                return start == null ? totalUvMap : windowUvMap;
            }
            return new BizCountMap();
        });
    }

    @Test
    @DisplayName("门店缺失 fail-closed 返回空结构")
    void shouldFailClosedWhenStoreMissing() {
        StoreHomeOverviewRes overview = domain.overview(null);
        assertEquals(0, overview.getCurrent().getPayOrderCount());
        assertTrue(domain.trend(null).getPoints().isEmpty());
    }

    @Test
    @DisplayName("近30天总览推导新客/复购/客单价, 上周期等长区间")
    void shouldDeriveOverviewMetrics() {
        LocalDate today = LocalDate.now();
        stubSumByQueryContent(
                mapOf(Map.of("pay_amount", Money.of(100000L), "pay_order_count", 3)),
                mapOf(Map.of("refund_amount", Money.of(5000L), "refund_order_count", 1)),
                mapOf(Map.of("uv_count", 10)),
                mapOf(Map.of("uv_count", 4)),
                mapOf(
                        Map.of("object_id", "1", "first_date", today.minusDays(2).toString()),
                        Map.of("object_id", "2", "first_date", today.minusDays(40).toString())),
                mapOf(
                        Map.of("object_id", "1", "order_cnt", 2),
                        Map.of("object_id", "3", "order_cnt", 1)));

        StoreHomeOverviewRes res = domain.overview(STORE_ID);

        StoreHomeOverviewRes.TradeMetrics current = res.getCurrent();
        assertEquals(3, current.getPayOrderCount());
        assertEquals(100000L, current.getPayAmount().getCent());
        assertEquals(5000L, current.getRefundAmount().getCent());
        assertEquals(1, current.getRefundOrderCount());
        assertEquals(4, current.getBuyerCount());
        // 首单日在近30天内的买家计入新客, 40 天前首购的不计入
        assertEquals(1, current.getNewBuyerCount());
        // 客单价 = 支付金额 / 支付订单数
        assertEquals(100000L / 3, current.getAvgOrderAmount().getCent());
        // 复购率 = 下单≥2次的买家(1人) / 有效购买人数(4人) × 100
        assertEquals(0, BigDecimal.valueOf(25.00).compareTo(current.getRepurchaseRate()));
    }

    @Test
    @DisplayName("近30天趋势按日补 0 保持折线连续")
    void shouldFillTrendZeroDays() {
        LocalDate today = LocalDate.now();
        stubSumByQueryContent(
                mapOf(
                        Map.of("stat_date", today.minusDays(5).toString(), "order_count", 2,
                                "pay_amount", Money.of(500L)),
                        Map.of("stat_date", today.toString(), "order_count", 1,
                                "pay_amount", Money.of(300L))),
                new BizCountMap(), new BizCountMap(), new BizCountMap(), new BizCountMap(), new BizCountMap());

        StoreHomeTrendRes res = domain.trend(STORE_ID);

        List<StoreHomeTrendRes.TrendPoint> points = res.getPoints();
        assertEquals(30, points.size());
        assertEquals(today.minusDays(29).toString(), points.get(0).getDate());
        assertEquals(today.toString(), points.get(29).getDate());
        assertEquals(2, points.get(24).getOrderCount());
        assertEquals(500L, points.get(24).getPayAmount().getCent());
        assertEquals(1, points.get(29).getOrderCount());
        assertEquals(300L, points.get(29).getPayAmount().getCent());
        // 无数据日补 0
        assertEquals(0, points.get(0).getOrderCount());
        assertEquals(Money.ZERO, points.get(0).getPayAmount());
    }

    @Test
    @DisplayName("门店上链统计: 透传数据集聚合口径, 核验通过率固定 100")
    void onchainSummary_mapsStatsAndFixedPassRate() {
        ChannelDatasetStatsDTO stats = new ChannelDatasetStatsDTO();
        stats.setTradeNodes(3L);
        stats.setTrustedEvidence(5L);
        when(datasetRecordRepository.stats(USER_ID, STORE_ID)).thenReturn(stats);

        StoreOnchainSummaryRes res = domain.onchainSummary(USER_ID, STORE_ID);

        assertEquals(3L, res.getTradeNodes());
        assertEquals(5L, res.getTrustedEvidence());
        assertEquals(BigDecimal.valueOf(100), res.getVerifyPassRate());
    }

    @Test
    @DisplayName("门店上链统计: storeId 不传透传 null (全部门店汇总)")
    void onchainSummary_nullStoreId_passesThrough() {
        ChannelDatasetStatsDTO stats = new ChannelDatasetStatsDTO();
        stats.setTradeNodes(7L);
        stats.setTrustedEvidence(9L);
        when(datasetRecordRepository.stats(USER_ID, null)).thenReturn(stats);

        StoreOnchainSummaryRes res = domain.onchainSummary(USER_ID, null);

        assertEquals(7L, res.getTradeNodes());
        assertEquals(9L, res.getTrustedEvidence());
    }

    @Test
    @DisplayName("门店上链统计: 缺渠道商账号 fail-closed 全零")
    void onchainSummary_noUser_empty() {
        StoreOnchainSummaryRes res = domain.onchainSummary(null, STORE_ID);

        assertEquals(0L, res.getTradeNodes());
        assertEquals(0L, res.getTrustedEvidence());
        assertEquals(BigDecimal.valueOf(100), res.getVerifyPassRate());
    }

    @Test
    @DisplayName("经营数据流: 门店缺失 fail-closed, 加购保留 null, 数据域常量 6")
    void shouldFailClosedWhenDataflowStoreMissing() {
        StoreDataflowRes res = domain.dataflow(USER_ID, null);

        assertEquals(0L, res.getPageExpose().getValue());
        assertNull(res.getAddToCart());
        assertEquals(6L, res.getDataDomains().getValue());
        assertNull(res.getDataDomains().getPrevValue());
        assertTrue(res.getDynamics().isEmpty());
        verifyNoInteractions(statSumDomain, datasetRecordRepository);
    }

    @Test
    @DisplayName("经营数据流: 12 项指标本期/上期区间正确, UV 去重, 上链双源, 轮播跳过未识别类型")
    void shouldDeriveDataflowAcrossTwoRanges() {
        LocalDate currentStart = LocalDate.now().minusDays(29);
        LocalDate previousStart = LocalDate.now().minusDays(59);
        List<Map<String, Object>> capturedFilters = new ArrayList<>();
        when(statSumDomain.sumAcrossTables(any(), anyMap(), any(), any(), any())).thenAnswer(invocation -> {
            Map<String, Object> filters = invocation.getArgument(1);
            capturedFilters.add(filters);
            DateTime start = invocation.getArgument(2);
            QuerySupport query = invocation.getArgument(4);
            String sql = String.join("|", query.getField());
            if (sql.contains("COUNT(DISTINCT object_id)")) {
                // 访客 uv: 本期 3 / 上期 1
                return mapOf(Map.of("uv_count", isCurrentRange(start) ? 3L : 1L));
            }
            if (sql.contains("flow_type") && sql.contains("event_time")) {
                // 轮播: 最新 2 行含一条未识别类型
                return mapOf(
                        Map.of("flow_type", "STORE_ORDER_PAY",
                                "event_time", Timestamp.valueOf(LocalDate.now().atTime(9, 30)), "count", 1L),
                        Map.of("flow_type", "NOT_A_TYPE",
                                "event_time", Timestamp.valueOf(LocalDate.now().atTime(8, 0)), "count", 1L));
            }
            return flowSumRows((String) filters.get("flow_type"), start);
        });
        when(datasetRecordRepository.statsByRange(eq(USER_ID), eq(STORE_ID), any(), any()))
                .thenAnswer(invocation -> {
                    LocalDateTime start = invocation.getArgument(2);
                    ChannelDatasetStatsDTO stats = new ChannelDatasetStatsDTO();
                    if (start.toLocalDate().equals(currentStart)) {
                        stats.setTradeNodes(30L);
                        stats.setTrustedEvidence(50L);
                    } else {
                        stats.setTradeNodes(5L);
                        stats.setTrustedEvidence(8L);
                    }
                    return stats;
                });

        StoreDataflowRes res = domain.dataflow(USER_ID, STORE_ID);

        assertEquals(12L, res.getPageExpose().getValue());
        assertEquals(3L, res.getPageExpose().getPrevValue());
        assertEquals(2L, res.getOrderPayCount().getValue());
        assertEquals(1L, res.getOrderPayCount().getPrevValue());
        assertEquals(0L, res.getDeliverCount().getValue());
        assertEquals(0L, res.getDeliverCount().getPrevValue());
        assertEquals(3L, res.getVisitorCount().getValue());
        assertEquals(1L, res.getVisitorCount().getPrevValue());
        assertEquals(30L, res.getTradeNodes().getValue());
        assertEquals(5L, res.getTradeNodes().getPrevValue());
        assertEquals(50L, res.getTrustedEvidence().getValue());
        assertEquals(8L, res.getTrustedEvidence().getPrevValue());
        assertNull(res.getAddToCart());
        assertEquals(6L, res.getDataDomains().getValue());
        assertEquals(1, res.getDynamics().size());
        assertEquals(BiEventType.STORE_ORDER_PAY, res.getDynamics().getFirst().getFlowType());
        // 所有 flow 查询只按 store_id 维度收口, 不串店
        assertTrue(capturedFilters.stream()
                .allMatch(filters -> Long.valueOf(STORE_ID).equals(filters.get("store_id"))));
    }

    /**
     * flow 计数行: 页面曝光本期 12 / 上期 3, 下单支付本期 2 / 上期 1, 其余全零
     */
    private BizCountMap flowSumRows(String flowType, DateTime start) {
        boolean current = isCurrentRange(start);
        long value;
        if ("STORE_PAGE_EXPOSE".equals(flowType)) {
            value = current ? 12L : 3L;
        } else if ("STORE_ORDER_PAY".equals(flowType)) {
            value = current ? 2L : 1L;
        } else {
            value = 0L;
        }
        return mapOf(Map.of("count", value));
    }

    /**
     * 判断查询区间开始日是否为本期(近 30 天)开始日
     */
    private boolean isCurrentRange(DateTime start) {
        return start != null && start.toLocalDateTime().toLocalDate().equals(LocalDate.now().minusDays(29));
    }
}
