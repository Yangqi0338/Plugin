package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.StoreGoodsSalesDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

/**
 * {@code GoodsSalesEventDomainImpl#onOrderGoodsSold} 门店维度写入测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。锁定三点: 每条含门店的 SKU 明细写一条门店销售事实,
 * 事件ID 逐行唯一且带门店后缀; 明细缺门店时回退事件头, 两处都缺则只跳过门店维度;
 * 重投递时每行事件ID 不漂移。本变更不回写门店总销量。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售出事件门店维度写入")
class GoodsSalesEventDomainImplStoreSalesTest {

    private static final Long STORE_ID = 9L;
    private static final Long ORDER_ID = 100L;
    private static final Long CHANNEL_ID = 300L;
    private static final String EVENT_ID = "evt-1";
    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2025, 3, 1, 10, 30);

    @Mock
    private BiEventWriteDomain eventWriteDomain;

    private GoodsSalesEventDomainImpl goodsSalesEventDomain;

    @BeforeEach
    void setUp() {
        goodsSalesEventDomain = new GoodsSalesEventDomainImpl(eventWriteDomain);
    }

    /**
     * 同一门店两条明细: 各写一条门店事实, 事件ID 互不相同且带门店后缀
     */
    @Test
    @DisplayName("同一门店多条明细逐行写事实")
    void shouldWriteStoreRowPerItem() {
        BiOrderGoodsSoldEvent event = event(STORE_ID, item(11L, 101L, 1001L, STORE_ID, 2),
                item(12L, 102L, 1002L, STORE_ID, 3));

        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);

        List<CapturedWrite> storeWrites = storeWrites(capturedWrites());
        assertEquals(2, storeWrites.size(), "两条明细须各写一条门店事实");

        StoreGoodsSalesDO first = assertInstanceOf(StoreGoodsSalesDO.class, storeWrites.get(0).entity());
        assertEquals(STORE_ID, first.getStoreId());
        assertEquals(CHANNEL_ID, first.getChannelId(), "渠道商取事件头");
        assertEquals(11L, first.getSkuOrderId());
        assertEquals(101L, first.getSpuId());
        assertEquals(1001L, first.getSkuId());
        assertEquals(2, first.getSalesCount());
        assertEquals(1200L, first.getPayAmount().getCent());
        assertEquals(Boolean.TRUE, first.getMemberOrder());

        StoreGoodsSalesDO second = assertInstanceOf(StoreGoodsSalesDO.class, storeWrites.get(1).entity());
        assertEquals(STORE_ID, second.getStoreId());
        assertEquals(12L, second.getSkuOrderId());
        assertEquals(102L, second.getSpuId());
        assertEquals(1002L, second.getSkuId());
        assertEquals(3, second.getSalesCount());
        assertEquals(1200L, second.getPayAmount().getCent());
        assertEquals(Boolean.TRUE, second.getMemberOrder());
        List<CapturedWrite> goodsWrites = capturedWrites().stream()
                .filter(w -> w.type() == BiEventType.ADMIN_GOODS_SOLD).toList();
        assertEquals(2, goodsWrites.size());
        assertTrue(goodsWrites.stream().map(w -> ((GoodsSalesDO) w.entity()).getMemberOrder())
                .allMatch(Boolean.TRUE::equals));

        assertEquals(EVENT_ID + ":11:store:9", storeWrites.get(0).eventId());
        assertEquals(EVENT_ID + ":12:store:9", storeWrites.get(1).eventId());
        assertNotEquals(storeWrites.get(0).eventId(), storeWrites.get(1).eventId(), "同一事件各行须各占唯一键");
        assertTrue(storeWrites.get(0).eventId().contains(":store:9"));
    }

    /**
     * 明细与事件头都无门店: 不写门店事实, 商品事实照常写入
     */
    @Test
    @DisplayName("无归属门店时跳过门店维度且不影响商品事实")
    void shouldSkipStoreRowWhenStoreIdMissingEverywhere() {
        BiOrderGoodsSoldEvent event = event(null, item(11L, 101L, 1001L, null, 2));

        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);

        List<CapturedWrite> all = capturedWrites();
        assertTrue(storeWrites(all).isEmpty(), "缺门店时不得写门店事实");
        assertEquals(1, all.stream().filter(w -> w.type() == BiEventType.ADMIN_GOODS_SOLD).count());
        assertInstanceOf(GoodsSalesDO.class,
                all.stream().filter(w -> w.type() == BiEventType.ADMIN_GOODS_SOLD).findFirst().orElseThrow().entity());
    }

    /**
     * 明细缺门店时回退事件头门店
     */
    @Test
    @DisplayName("明细缺门店时回退事件头门店")
    void shouldFallbackToEventStoreId() {
        BiOrderGoodsSoldEvent event = event(STORE_ID, item(11L, 101L, 1001L, null, 4));

        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);

        List<CapturedWrite> storeWrites = storeWrites(capturedWrites());
        assertEquals(1, storeWrites.size());
        StoreGoodsSalesDO entity = assertInstanceOf(StoreGoodsSalesDO.class, storeWrites.get(0).entity());
        assertEquals(STORE_ID, entity.getStoreId());
        assertEquals(EVENT_ID + ":11:store:9", storeWrites.get(0).eventId());
    }

    /**
     * 重投递: 每行事件ID 与首次一致(去重交给数据库 event_id 唯一键)
     */
    @Test
    @DisplayName("重复投递时事件ID不漂移")
    void shouldKeepEventIdsStableOnRedelivery() {
        BiOrderGoodsSoldEvent event = event(STORE_ID, item(11L, 101L, 1001L, STORE_ID, 2),
                item(12L, 102L, 1002L, STORE_ID, 3));

        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);
        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);

        List<String> eventIds = eventIds(storeWrites(capturedWrites()));
        assertEquals(4, eventIds.size(), "两次投递各写两行门店事实");
        assertEquals(eventIds.subList(0, 2), eventIds.subList(2, 4), "重投递每行事件ID 须与首次完全相同");
    }

    /**
     * 渠道商采购单仍写入历史事实, 但标记为非会员订单供 MMT 口径排除
     */
    @Test
    @DisplayName("渠道商采购单标记为非会员订单")
    void shouldMarkChannelProcurementRowsAsNonMemberOrder() {
        BiOrderGoodsSoldEvent event = event(STORE_ID, item(11L, 101L, 1001L, STORE_ID, 2));
        event.setOrderType(OrderEnum.OrderType.CHANNEL);

        goodsSalesEventDomain.onOrderGoodsSold(event, EVENT_ID);

        List<CapturedWrite> writes = capturedWrites();
        assertTrue(writes.stream().filter(w -> w.type() == BiEventType.ADMIN_GOODS_SOLD)
                .allMatch(w -> Boolean.FALSE.equals(((GoodsSalesDO) w.entity()).getMemberOrder())));
        assertTrue(storeWrites(writes).stream()
                .allMatch(w -> Boolean.FALSE.equals(((StoreGoodsSalesDO) w.entity()).getMemberOrder())));
    }

    /**
     * 抓取全部宽表写入, 按调用顺序返回实体、事件类型与事件ID
     */
    private List<CapturedWrite> capturedWrites() {
        ArgumentCaptor<BIBaseDO> entityCaptor = ArgumentCaptor.forClass(BIBaseDO.class);
        ArgumentCaptor<BiEventType> typeCaptor = ArgumentCaptor.forClass(BiEventType.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(eventWriteDomain, atLeastOnce()).write(entityCaptor.capture(), any(), any(), any(),
                typeCaptor.capture(), any(), eventIdCaptor.capture());

        List<BIBaseDO> entities = entityCaptor.getAllValues();
        List<BiEventType> types = typeCaptor.getAllValues();
        List<String> eventIds = eventIdCaptor.getAllValues();
        List<CapturedWrite> writes = new ArrayList<>(types.size());
        for (int i = 0; i < types.size(); i++) {
            writes.add(new CapturedWrite(entities.get(i), types.get(i), eventIds.get(i)));
        }
        return writes;
    }

    private List<CapturedWrite> storeWrites(List<CapturedWrite> writes) {
        return writes.stream().filter(w -> w.type() == BiEventType.ADMIN_STORE_GOODS_SOLD).toList();
    }

    private List<String> eventIds(List<CapturedWrite> writes) {
        return writes.stream().map(CapturedWrite::eventId).toList();
    }

    private BiOrderGoodsSoldEvent event(Long storeId, BiOrderGoodsSoldItem... items) {
        BiOrderGoodsSoldEvent event = new BiOrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setChannelId(CHANNEL_ID);
        event.setStoreId(storeId);
        event.setOrderType(OrderEnum.OrderType.MEMBER);
        event.setOccurredAt(OCCURRED_AT);
        event.setOrderItemList(List.of(items));
        return event;
    }

    private BiOrderGoodsSoldItem item(Long skuOrderId, Long spuId, Long skuId, Long storeId, Integer count) {
        BiOrderGoodsSoldItem item = new BiOrderGoodsSoldItem();
        item.setSkuOrderId(skuOrderId);
        item.setSpuId(spuId);
        item.setSkuId(skuId);
        item.setStoreId(storeId);
        item.setCount(count);
        item.setGoodsAmount(com.newzkl.platform.base.common.core.model.money.Money.of(1200L));
        return item;
    }

    /** 一条被抓取的宽表写入 */
    private record CapturedWrite(BIBaseDO entity, BiEventType type, String eventId) {
    }
}
