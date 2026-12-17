package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsCollectEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 门店商品收藏消费者: 门店经营数据流收藏增量
 *
 * <p>收藏成功 +1, 只加不减(取消收藏不投递); 幂等键为消息扩展里的 eventId, 本类透传不判重</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.GOODS_COLLECT_BI_MESSAGE, tag = MQ.Tag.GOODS_COLLECT)
public class GoodsCollectBiConsumer extends AbstractMessageMQPushConsumer<BiGoodsCollectEvent> {

    private final StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiGoodsCollectEvent message, Map<String, Object> extMap) {
        storeFlowEventDomain.onCollect(message, BiMessageExtUtils.eventId(extMap));
    }
}
