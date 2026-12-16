package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.MmtHomeCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import com.newzkl.platform.plugin.bi.model.enums.BiErrorCode;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.MmtHomePeriod;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MmtHomeRankTest {

    @Mock
    private BiStatSumDomain statSumDomain;

    @Mock
    private MmtHomeCurrentValueApi currentValueApi;

    @Test
    void ranksGoodsBySalesWithFullDenominatorShareAndTieBreakers() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setChannelIds(Set.of(10L, 20L));
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY,
                LocalDateTime.of(2026, 12, 15, 10, 30));
        ArgumentCaptor<Map<String, Object>> filtersCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<QuerySupport> queryCaptor = ArgumentCaptor.forClass(QuerySupport.class);
        when(statSumDomain.sumAcrossTablesByTime(eq(GoodsSalesDO.class), filtersCaptor.capture(), any(), any(),
                queryCaptor.capture())).thenReturn(rows(
                row("spu_id", 101L, "sales_count", 4, "pay_amount", Money.of(4000L), "order_count", 1L),
                row("spu_id", 202L, "sales_count", 2, "pay_amount", Money.of(500L), "order_count", 1L),
                row("spu_id", 201L, "sales_count", 1, "pay_amount", Money.of(300L), "order_count", 1L),
                row("spu_id", 205L, "sales_count", 1, "pay_amount", Money.of(100L), "order_count", 1L),
                row("spu_id", 204L, "sales_count", 1, "pay_amount", Money.of(100L), "order_count", 1L),
                row("spu_id", 203L, "sales_count", 1, "pay_amount", Money.of(100L), "order_count", 1L)));
        when(currentValueApi.spuBriefs(anyCollection())).thenReturn(Map.of(
                101L, spuBrief(101L, "商品101", "img101")));

        List<MmtGoodsRankRes> ranks = new MmtHomeRankDomainImpl(statSumDomain, currentValueApi)
                .goodsTop5(scope, window);

        Map<String, Object> filters = filtersCaptor.getValue();
        assertEquals(BiEventType.ADMIN_GOODS_SOLD.name(), filters.get("event_type"));
        assertEquals(Set.of(10L, 20L), filters.get("channel_id"));
        assertEquals(Boolean.TRUE, filters.get("member_order"));
        assertTrue(queryCaptor.getValue().getGroupField().contains("spu_id"));
        assertTrue(queryCaptor.getValue().getField().stream()
                .anyMatch(field -> field.contains("COUNT(DISTINCT fact_id)")));
        assertEquals(5, ranks.size());
        MmtGoodsRankRes first = ranks.getFirst();
        assertEquals(1, first.getRank());
        assertEquals(101L, first.getSpuId());
        assertEquals("商品101", first.getName());
        assertEquals("img101", first.getImage());
        assertEquals(4, first.getSalesCount());
        assertEquals(1, first.getOrderCount());
        assertEquals(4000L, first.getSalesAmount().getCent());
        assertEquals(new BigDecimal("40.00"), first.getSharePercent());
        assertEquals(202L, ranks.get(1).getSpuId());
        assertEquals(201L, ranks.get(2).getSpuId());
        assertEquals(203L, ranks.get(3).getSpuId());
        assertEquals(204L, ranks.get(4).getSpuId());
    }

    @Test
    void keepsRankWhenSpuBriefMissingAndReturnsEmptyForNoData() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setChannelIds(Set.of(10L));
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY,
                LocalDateTime.of(2026, 12, 15, 10, 30));
        when(statSumDomain.sumAcrossTablesByTime(eq(GoodsSalesDO.class), anyMap(), any(), any(), any()))
                .thenReturn(rows(
                        row("spu_id", 101L, "sales_count", 4, "pay_amount", Money.of(4000L), "order_count", 1L)))
                .thenReturn(null);
        when(currentValueApi.spuBriefs(anyCollection())).thenReturn(Map.of());

        MmtHomeRankDomainImpl domain = new MmtHomeRankDomainImpl(statSumDomain, currentValueApi);
        List<MmtGoodsRankRes> ranks = domain.goodsTop5(scope, window);
        assertEquals(1, ranks.size());
        assertNull(ranks.getFirst().getName());
        assertNull(ranks.getFirst().getImage());
        assertEquals(new BigDecimal("100.00"), ranks.getFirst().getSharePercent());

        assertTrue(domain.goodsTop5(scope, window).isEmpty());
    }

    @Test
    void ranksStoresByAmountWithTieBreakersAndCurrentValues() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L, 2L, 3L));
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.LAST_7_DAYS,
                LocalDateTime.of(2026, 12, 15, 10, 30));
        ArgumentCaptor<Map<String, Object>> filtersCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<QuerySupport> queryCaptor = ArgumentCaptor.forClass(QuerySupport.class);
        when(statSumDomain.sumAcrossTablesByTime(eq(StoreGoodsSalesDO.class), filtersCaptor.capture(), any(), any(),
                queryCaptor.capture())).thenReturn(rows(
                row("store_id", 1L, "pay_amount", Money.of(11000L), "sales_count", 5, "order_count", 2L,
                        "row_count", 2L, "amount_row_count", 2L),
                row("store_id", 2L, "pay_amount", Money.of(10000L), "sales_count", 4, "order_count", 1L,
                        "row_count", 1L, "amount_row_count", 1L),
                row("store_id", 3L, "pay_amount", Money.of(11000L), "sales_count", 5, "order_count", 1L,
                        "row_count", 1L, "amount_row_count", 1L)));
        when(currentValueApi.storeBriefs(anyCollection(), eq(1L))).thenReturn(Map.of(
                1L, storeBrief(1L, "门店1", true),
                3L, storeBrief(3L, "门店3", false)));
        when(currentValueApi.listedGoodsCount(anyCollection())).thenReturn(Map.of(1L, 7, 3L, 5));
        when(currentValueApi.memberCount(anyCollection())).thenReturn(Map.of(1L, 3, 3L, 2));

        List<MmtStoreRankRes> ranks = new MmtHomeRankDomainImpl(statSumDomain, currentValueApi)
                .storeTop5(scope, window, 1L);

        Map<String, Object> filters = filtersCaptor.getValue();
        assertEquals(BiEventType.ADMIN_STORE_GOODS_SOLD.name(), filters.get("event_type"));
        assertEquals(Set.of(1L, 2L, 3L), filters.get("store_id"));
        assertEquals(Boolean.TRUE, filters.get("member_order"));
        assertTrue(queryCaptor.getValue().getGroupField().contains("store_id"));
        assertTrue(queryCaptor.getValue().getField().stream()
                .anyMatch(field -> field.contains("COUNT(DISTINCT fact_id)")));
        assertEquals(3, ranks.size());
        assertEquals(1L, ranks.get(0).getStoreId());
        assertEquals(3L, ranks.get(1).getStoreId());
        assertEquals(2L, ranks.get(2).getStoreId());
        MmtStoreRankRes first = ranks.get(0);
        assertEquals("门店1", first.getName());
        assertEquals("code-1", first.getStoreCode());
        assertEquals(true, first.getSelfOperated());
        assertEquals(7, first.getListedGoodsCount());
        assertEquals(3, first.getMemberCount());
        assertEquals(5, first.getSalesCount());
        assertEquals(2, first.getOrderCount());
        assertEquals(11000L, first.getSalesAmount().getCent());
        MmtStoreRankRes missing = ranks.get(2);
        assertNull(missing.getName());
        assertNull(missing.getStoreCode());
        assertNull(missing.getSelfOperated());
        assertEquals(0, missing.getListedGoodsCount());
        assertEquals(0, missing.getMemberCount());
    }

    @Test
    void reportsStoreBlockUnavailableWhenHistoricalAmountMissing() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L));
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY,
                LocalDateTime.of(2026, 12, 15, 10, 30));
        when(statSumDomain.sumAcrossTablesByTime(eq(StoreGoodsSalesDO.class), anyMap(), any(), any(), any()))
                .thenReturn(rows(
                        row("store_id", 1L, "pay_amount", Money.of(11000L), "sales_count", 5, "order_count", 1L,
                                "row_count", 2L, "amount_row_count", 1L)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> new MmtHomeRankDomainImpl(statSumDomain, currentValueApi).storeTop5(scope, window, 1L));

        assertEquals(BiErrorCode.MMT_HOME_DATA_UNAVAILABLE.getCode(), error.getCode());
        verifyNoInteractions(currentValueApi);
    }

    @Test
    void returnsEmptyForEmptyScopeAndNoData() {
        MmtHomeRankDomainImpl domain = new MmtHomeRankDomainImpl(statSumDomain, currentValueApi);
        MmtHomeWindow window = MmtHomeWindow.of(MmtHomePeriod.TODAY,
                LocalDateTime.of(2026, 12, 15, 10, 30));
        MmtHomeScope emptyScope = new MmtHomeScope();
        assertTrue(domain.goodsTop5(emptyScope, window).isEmpty());
        assertTrue(domain.storeTop5(emptyScope, window, 1L).isEmpty());
        verifyNoInteractions(statSumDomain, currentValueApi);
    }

    private MmtSpuBrief spuBrief(Long spuId, String name, String image) {
        MmtSpuBrief brief = new MmtSpuBrief();
        brief.setSpuId(spuId);
        brief.setName(name);
        brief.setImage(image);
        return brief;
    }

    private MmtStoreBrief storeBrief(Long storeId, String name, boolean selfOperated) {
        MmtStoreBrief brief = new MmtStoreBrief();
        brief.setStoreId(storeId);
        brief.setStoreCode("code-" + storeId);
        brief.setName(name);
        brief.setLogo("logo-" + storeId);
        brief.setSelfOperated(selfOperated);
        return brief;
    }

    private BizCountMap rows(Map<String, Object>... rows) {
        BizCountMap map = new BizCountMap();
        for (Map<String, Object> row : rows) {
            map.add(row);
        }
        return map;
    }

    private Map<String, Object> row(Object... kv) {
        Map<String, Object> row = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            row.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return row;
    }
}
