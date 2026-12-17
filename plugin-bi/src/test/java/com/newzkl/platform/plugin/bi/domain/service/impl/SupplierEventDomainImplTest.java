package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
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
import static org.junit.jupiter.api.Assertions.assertNull;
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
    private static final Long CHANNEL_ID = 88L;
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    @Mock
    private VideoDomain videoDomain;

    private SupplierEventDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new SupplierEventDomainImpl(eventWriteDomain, videoDomain);
    }

    @Test
    @DisplayName("支付成功按供应商只写一条交易行并逐明细写商品销售")
    void shouldWriteTradeOnceAndGoodsRowsPerItem() {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setChannelId(CHANNEL_ID);
        event.setMemberId(MEMBER_ID);
        event.setOccurredAt(OCCURRED_AT);
        event.setOrderItemList(List.of(item(1001L, 1L, 10L, Money.of(1000L), null),
                item(1002L, 2L, 20L, Money.of(2000L), null)));

        domain.onOrderPaySuccess(event, "evt-1");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<BiEventType> eventTypeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        verify(eventWriteDomain, atLeastOnce()).write(captor.capture(), any(), any(), any(),
                eventTypeCaptor.capture(), any(), any());
        List<BIBaseDO> rows = captor.getAllValues();
        List<TradeDO> trades = rows.stream().filter(TradeDO.class::isInstance).map(TradeDO.class::cast).toList();
        List<GoodsSalesDO> goods = rows.stream().filter(GoodsSalesDO.class::isInstance)
                .map(GoodsSalesDO.class::cast).toList();
        List<UvDO> uvs = rows.stream().filter(UvDO.class::isInstance).map(UvDO.class::cast).toList();

        assertEquals(1, trades.size(), "同一供应商同一订单只写一条支付交易行");
        assertEquals(1, trades.getFirst().getPayOrderCount());
        assertEquals(Money.of(3000L), trades.getFirst().getPayAmount());
        assertEquals(CHANNEL_ID, trades.getFirst().getChannelId());
        assertEquals("2025-03-01", trades.getFirst().getStatDate());
        assertNull(trades.getFirst().getStoreId(), "明细无门店归属时落 NULL 行, 供应商级不丢数");
        assertEquals(2, goods.size());
        assertEquals(1, uvs.size());
        assertTrue(eventTypeCaptor.getAllValues().contains(BiEventType.SUPPLIER_UV_PAY_BUYER));
        assertEquals(String.valueOf(MEMBER_ID), uvs.getFirst().getObjectId());
    }

    @Test
    @DisplayName("支付成功明细跨店时按供应商×门店分组各写一条交易行与买家UV行")
    void shouldSplitTradeAndUvRowsByStore() {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setChannelId(CHANNEL_ID);
        event.setMemberId(MEMBER_ID);
        event.setOccurredAt(OCCURRED_AT);
        event.setOrderItemList(List.of(item(1001L, 1L, 10L, Money.of(1000L), 66L),
                item(1002L, 2L, 20L, Money.of(2000L), 66L),
                item(1003L, 3L, 30L, Money.of(500L), 77L)));

        domain.onOrderPaySuccess(event, "evt-store");

        ArgumentCaptor<BIBaseDO> captor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain, atLeastOnce()).write(captor.capture(), any(), any(), any(),
                any(), any(), eventIdCaptor.capture());
        List<BIBaseDO> rows = captor.getAllValues();
        List<TradeDO> trades = rows.stream().filter(TradeDO.class::isInstance).map(TradeDO.class::cast).toList();
        List<UvDO> uvs = rows.stream().filter(UvDO.class::isInstance).map(UvDO.class::cast).toList();

        assertEquals(2, trades.size(), "跨店订单按供应商×门店各写一条交易行");
        TradeDO store66 = trades.stream().filter(t -> Long.valueOf(66L).equals(t.getStoreId())).findFirst().orElseThrow();
        TradeDO store77 = trades.stream().filter(t -> Long.valueOf(77L).equals(t.getStoreId())).findFirst().orElseThrow();
        assertEquals(Money.of(3000L), store66.getPayAmount());
        assertEquals(1, store66.getPayOrderCount());
        assertEquals(Money.of(500L), store77.getPayAmount());
        assertEquals(1, store77.getPayOrderCount());
        assertEquals(2, uvs.size(), "同一买家同日在不同门店各记一行UV");
        assertTrue(uvs.stream().allMatch(u -> String.valueOf(MEMBER_ID).equals(u.getObjectId())));
        assertTrue(eventIdCaptor.getAllValues().contains("evt-store:trade:" + SUPPLIER_ID + ":66"));
        assertTrue(eventIdCaptor.getAllValues().contains("evt-store:trade:" + SUPPLIER_ID + ":77"));
        assertTrue(eventIdCaptor.getAllValues().contains("evt-store:uv:" + SUPPLIER_ID + ":66"));
        assertTrue(eventIdCaptor.getAllValues().contains("evt-store:uv:" + SUPPLIER_ID + ":77"));
    }

    @Test
    @DisplayName("退款成功写交易退款与商品销售退款明细")
    void shouldWriteRefundRows() {
        BiRefundPassEvent event = new BiRefundPassEvent();
        event.setId(200L);
        event.setOrderId(ORDER_ID);
        event.setSupplierId(SUPPLIER_ID);
        event.setStoreId(66L);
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
        assertEquals(66L, trade.getStoreId(), "退款交易行携带订单归属门店");
        assertTrue(factIdCaptor.getAllValues().stream().allMatch(id -> Long.valueOf(200L).equals(id)));
    }

    @Test
    @DisplayName("全部发货完成写一条供货订单交易行")
    void shouldWriteSupplyOrderRow() {
        BiOrderDeliveryDoneEvent event = new BiOrderDeliveryDoneEvent(ORDER_ID, "ORD-1", SUPPLIER_ID, 66L,
                OCCURRED_AT, 22L);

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
        assertEquals(66L, trade.getStoreId(), "供货交易行携带订单归属门店");
        assertEquals(ORDER_ID, factIdCaptor.getValue());
        assertEquals("evt-5:trade:" + SUPPLIER_ID + ":66", eventIdCaptor.getValue());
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

    private BiOrderGoodsSoldItem item(Long skuOrderId, Long spuId, Long skuId, Money amount, Long storeId) {
        BiOrderGoodsSoldItem item = new BiOrderGoodsSoldItem();
        item.setSkuOrderId(skuOrderId);
        item.setSpuId(spuId);
        item.setSkuId(skuId);
        item.setSupplierId(SUPPLIER_ID);
        item.setStoreId(storeId);
        item.setCount(1);
        item.setSupplierAmount(amount);
        return item;
    }
}
