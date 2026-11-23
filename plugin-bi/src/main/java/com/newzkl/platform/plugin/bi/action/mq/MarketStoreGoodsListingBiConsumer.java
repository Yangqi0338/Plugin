package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.event.StoreGoodsMarketActivityEvent;
import com.newzkl.platform.plugin.bi.domain.service.impl.SupplierMarketOverviewDomain;
import lombok.RequiredArgsConstructor;

import java.util.Map;

/**
 * 消费市场来源店铺商品的上架事件
 */
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.STORE_GOODS_MARKET_ACTIVITY_BI_MESSAGE, tag = MQ.Tag.STORE_GOODS_MARKET_ACTIVITY)
public class MarketStoreGoodsListingBiConsumer extends AbstractMessageMQPushConsumer<StoreGoodsMarketActivityEvent> {

    private final SupplierMarketOverviewDomain domain;

    @Override
    public void remoteProcess(StoreGoodsMarketActivityEvent message, Map<String, Object> extMap) {
        domain.recordListing(message.getStoreGoodsId(), message.getOccurredAt());
    }
}
