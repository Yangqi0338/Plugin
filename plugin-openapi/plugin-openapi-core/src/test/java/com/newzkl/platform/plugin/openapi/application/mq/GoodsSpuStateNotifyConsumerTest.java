package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsSpuStateNotifyConsumer#accountIdList} 多 SPU 合并测试
 *
 * <p>纯 JUnit 5 + Mockito。锁定: 遍历 spuIdList 逐个反查渠道,
 * 合并去重且保序 (LinkedHashSet); 单 spu 反查返回 null 时跳过该 spu;
 * 空 spuIdList 返回空列表。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品SPU状态通知收件人合并")
class GoodsSpuStateNotifyConsumerTest {

    @Mock
    private GoodsRelationDomain goodsRelationDomain;

    @InjectMocks
    private GoodsSpuStateNotifyConsumer consumer;

    /**
     * 两个 SPU 各自反查: 并集去重 含两边渠道 保序
     */
    @Test
    @DisplayName("spuIdList=[a,b] 合并去重含两边渠道")
    void multiSpuMergedAndDeduplicated() {
        when(goodsRelationDomain.channelIdListBySpuId(11L)).thenReturn(List.of(1L, 2L));
        when(goodsRelationDomain.channelIdListBySpuId(22L)).thenReturn(List.of(2L, 3L));

        GoodsSaleStateEvent event = new GoodsSaleStateEvent();
        event.setSpuIdList(List.of(11L, 22L));

        List<Long> accountIds = consumer.accountIdList(event);

        assertEquals(List.of(1L, 2L, 3L), accountIds);
    }

    /**
     * 某 SPU 反查返回 null: 跳过该 spu 不影响其余
     */
    @Test
    @DisplayName("单 spu 返回 null 时跳过")
    void nullChannelListSkipped() {
        when(goodsRelationDomain.channelIdListBySpuId(11L)).thenReturn(null);
        when(goodsRelationDomain.channelIdListBySpuId(22L)).thenReturn(List.of(3L));

        GoodsSaleStateEvent event = new GoodsSaleStateEvent();
        event.setSpuIdList(List.of(11L, 22L));

        List<Long> accountIds = consumer.accountIdList(event);

        assertEquals(List.of(3L), accountIds);
    }

    /**
     * 单元素 spuIdList: 行为不变
     */
    @Test
    @DisplayName("单元素行为不变")
    void singleSpuUnchanged() {
        when(goodsRelationDomain.channelIdListBySpuId(11L)).thenReturn(List.of(1L, 2L));

        GoodsSaleStateEvent event = new GoodsSaleStateEvent();
        event.setSpuIdList(List.of(11L));

        List<Long> accountIds = consumer.accountIdList(event);

        assertEquals(List.of(1L, 2L), accountIds);
    }

    /**
     * 空 spuIdList: 返回空列表 不触反查
     */
    @Test
    @DisplayName("空 spuIdList 返回空列表")
    void emptySpuListReturnsEmpty() {
        GoodsSaleStateEvent event = new GoodsSaleStateEvent();
        event.setSpuIdList(Collections.emptyList());

        List<Long> accountIds = consumer.accountIdList(event);

        assertTrue(accountIds.isEmpty());
    }

    @Test
    void splitBeforeLookingUpRecipients() {
        var event = new GoodsSaleStateEvent(List.of(11L, 22L, 11L), 1, 2, java.time.LocalDateTime.now());
        assertEquals(List.of(new GoodsSaleStateEvent(List.of(11L), 1, 2, event.getOccurredAt()),
                new GoodsSaleStateEvent(List.of(22L), 1, 2, event.getOccurredAt())), consumer.split(event));
    }
}
