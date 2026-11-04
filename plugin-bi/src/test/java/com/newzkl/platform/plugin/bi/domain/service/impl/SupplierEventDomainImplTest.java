package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TrafficDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.SupplierGoodsBehaviorType;
import com.newzkl.platform.plugin.bi.model.enums.SupplierUvMetricType;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsBehaviorEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("供应商工作台事件写入")
class SupplierEventDomainImplTest {

    private static final Long SUPPLIER_ID = 11L;
    private static final Long ORDER_ID = 100L;
    private static final Long MEMBER_ID = 9L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    private SupplierEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SupplierEventDomainImpl(eventWriteDomain);
    }

    @Test
    @DisplayName("支付成功按供应商只写一条交易行并逐明细写商品销售")
    void shouldWriteTradeOnceAndGoodsRowsPerItem() {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setMemberId(MEMBER_ID);
        event.setOccurredAt(OCCURRED_AT);
        event.setOrderItemList(List.of(item(1001L, 1L, 10L, Money.of(1000L)),
                item(1002L, 2L, 20L, Money.of(2000L))));

        domain.onOrderPaySuccess(event, "evt-1");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain, atLeastOnce()).write(captor.capture(), any(), any(), any(), any(), any(), any());
        List<BIBaseDO> rows = captor.getAllValues();
        List<TradeDO> trades = rows.stream().filter(TradeDO.class::isInstance).map(TradeDO.class::cast).toList();
        List<GoodsSalesDO> goods = rows.stream().filter(GoodsSalesDO.class::isInstance)
                .map(GoodsSalesDO.class::cast).toList();
        List<UvDO> uvs = rows.stream().filter(UvDO.class::isInstance).map(UvDO.class::cast).toList();

        assertEquals(1, trades.size(), "同一供应商同一订单只写一条支付交易行");
        assertEquals(1, trades.getFirst().getPayOrderCount());
        assertEquals(Money.of(3000L), trades.getFirst().getPayAmount());
        assertEquals("2025-03-01", trades.getFirst().getStatDate());
        assertEquals(2, goods.size());
        assertEquals(1, uvs.size());
        assertEquals(SupplierUvMetricType.PAY_BUYER, uvs.getFirst().getMetricType());
        assertEquals(String.valueOf(MEMBER_ID), uvs.getFirst().getObjectId());
    }

    @Test
    @DisplayName("退款成功写交易退款与商品销售退款明细")
    void shouldWriteRefundRows() {
        BiRefundPassEvent event = new BiRefundPassEvent();
        event.setId(200L);
        event.setOrderId(ORDER_ID);
        event.setSupplierId(SUPPLIER_ID);
        event.setSupplierAmount(Money.of(500L));
        event.setOccurredAt(OCCURRED_AT);
        BiRefundPassEvent.BiRefundItem item = new BiRefundPassEvent.BiRefundItem();
        item.setSkuOrderId(1001L);
        item.setSpuId(1L);
        item.setSkuId(10L);
        item.setCount(1);
        item.setSupplierAmount(Money.of(500L));
        event.setItem(List.of(item));

        domain.onOrderRefundSuccess(event, "evt-2");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<Long> factIdCaptor = ArgumentCaptor.forClass(Long.class);
        verify(eventWriteDomain, atLeastOnce()).write(captor.capture(), any(), any(),
                factIdCaptor.capture(), any(), any(), any());
        List<BIBaseDO> rows = captor.getAllValues();
        assertTrue(rows.stream().anyMatch(TradeDO.class::isInstance));
        assertTrue(rows.stream().anyMatch(GoodsSalesDO.class::isInstance));
        TradeDO trade = (TradeDO) rows.stream().filter(TradeDO.class::isInstance).findFirst().orElseThrow();
        assertEquals(Money.of(500L), trade.getRefundAmount());
        assertTrue(factIdCaptor.getAllValues().stream().allMatch(id -> Long.valueOf(200L).equals(id)));
    }

    @Test
    @DisplayName("商品访问按行为枚举写流量与访客 UV")
    void shouldWriteVisitTrafficAndUv() {
        BiGoodsBehaviorEvent event = new BiGoodsBehaviorEvent(SUPPLIER_ID, 1L, 10L, "visitor-1", "VISIT", OCCURRED_AT);

        domain.onGoodsBehavior(event, "evt-4");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        verify(eventWriteDomain, times(2)).write(captor.capture(), any(), any(), any(), any(), any(), any());
        List<BIBaseDO> rows = captor.getAllValues();
        TrafficDO traffic = (TrafficDO) rows.stream().filter(TrafficDO.class::isInstance).findFirst().orElseThrow();
        UvDO uv = (UvDO) rows.stream().filter(UvDO.class::isInstance).findFirst().orElseThrow();
        assertEquals(SupplierGoodsBehaviorType.VISIT, traffic.getBehaviorType());
        assertEquals(SupplierUvMetricType.GOODS_VISIT, uv.getMetricType());
    }

    @Test
    @DisplayName("全部发货完成写一条供货订单交易行")
    void shouldWriteSupplyOrderRow() {
        BiOrderDeliveryDoneEvent event = new BiOrderDeliveryDoneEvent(ORDER_ID, "ORD-1", SUPPLIER_ID, OCCURRED_AT);

        domain.onOrderDelivered(event, "evt-5");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<Long> factIdCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(captor.capture(), any(), any(), factIdCaptor.capture(),
                eq(BiEventType.SUPPLIER_TRADE_DELIVER), any(), eventIdCaptor.capture());
        TradeDO trade = (TradeDO) captor.getValue();
        assertEquals(1, trade.getSupplyOrderCount());
        assertEquals(ORDER_ID, trade.getSupplierOrderId());
        assertEquals("2025-03-01", trade.getStatDate());
        assertEquals(ORDER_ID, factIdCaptor.getValue());
        assertEquals("evt-5:trade:" + SUPPLIER_ID, eventIdCaptor.getValue());
    }

    @Test
    @DisplayName("结算实际入账金额扣除保证金抽成")
    void shouldWriteSettlementCreditedAmount() {
        BiSettleDoneEvent event = new BiSettleDoneEvent();
        event.setSettleRecordId(300L);
        event.setSupplierId(SUPPLIER_ID);
        event.setSettleAmount(Money.of(1000L));
        event.setDepositAmount(Money.of(200L));
        event.setOccurredAt(OCCURRED_AT);

        domain.onSettlement(event, "evt-3");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<Long> factIdCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain).write(captor.capture(), any(), any(), factIdCaptor.capture(), any(), any(),
                eventIdCaptor.capture());
        SettlementDO row = (SettlementDO) captor.getValue();
        assertEquals(Money.of(800L), row.getSettleAmount());
        assertEquals(300L, factIdCaptor.getValue());
        assertEquals("evt-3", eventIdCaptor.getValue());
    }

    private BiOrderGoodsSoldItem item(Long skuOrderId, Long spuId, Long skuId, Money amount) {
        BiOrderGoodsSoldItem item = new BiOrderGoodsSoldItem();
        item.setSkuOrderId(skuOrderId);
        item.setSpuId(spuId);
        item.setSkuId(skuId);
        item.setSupplierId(SUPPLIER_ID);
        item.setCount(1);
        item.setSupplierAmount(amount);
        return item;
    }
}
