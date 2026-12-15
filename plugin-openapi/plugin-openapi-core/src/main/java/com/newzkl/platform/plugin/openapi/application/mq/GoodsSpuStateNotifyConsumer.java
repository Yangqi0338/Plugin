package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品上下架开发者回调
 *
 * <p>收件人为订阅该 SPU 的渠道商 由 biz-market 反查</p>
 *
 * @author KC
 */
@MQConsumer(consumerGroup = MQ.Tag.OPENAPI_GOODS_SPU_STATE_MESSAGE, tag = {MQ.Tag.GOODS_SPU_STATE_EVENT})
public class GoodsSpuStateNotifyConsumer extends AbstractDeveloperNotifyConsumer<GoodsSaleStateEvent> {

    @Autowired
    private GoodsRelationDomain goodsRelationDomain;

    // 不同 SPU 的收件人可能不同，先拆分再查渠道，避免泄露其它渠道的 ID。
    @Override
    protected List<GoodsSaleStateEvent> split(GoodsSaleStateEvent message) {
        if (CollUtil.isEmpty(message.getSpuIdList())) {
            return List.of();
        }
        return message.getSpuIdList().stream().filter(java.util.Objects::nonNull).distinct()
                .map(id -> new GoodsSaleStateEvent(List.of(id), message.getSourceState(),
                        message.getNewState(), message.getOccurredAt())).toList();
    }

    @Override
    protected List<Long> accountIdList(GoodsSaleStateEvent message) {
        if (CollUtil.isEmpty(message.getSpuIdList())) {
            return Collections.emptyList();
        }
        Set<Long> channelIds = new LinkedHashSet<>();
        for (Long spuId : message.getSpuIdList()) {
            List<Long> channelIdList = message.getNewState() != null && !SpuEnum.State.SALE.getCode().equals(message.getNewState())
                    ? goodsRelationDomain.downstreamForRemoval(spuId)
                    : goodsRelationDomain.channelIdListBySpuId(spuId);
            if (channelIdList != null) {
                channelIds.addAll(channelIdList);
            }
        }
        return new ArrayList<>(channelIds);
    }

    @Override
    protected Object body(GoodsSaleStateEvent message, Map<String, Object> extMap) {
        return message;
    }
}
