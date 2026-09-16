package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSkuChangeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 供应商 SKU 删除消费者
 *
 * <p>消费 {@code goods:sku:delete}: SPU 下架时其 SKU 整体移出在架集合, 在架期间删除 SKU 也走本 tag。
 * 归属账号由生产方随负载携带, 消费侧不反查商品域。
 * 新增与删除共用同一负载但增量符号相反, 故各配一个消费者类与消费组</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SKU_DELETE_EVENT_BI_MESSAGE, tag = MQ.Tag.GOODS_SKU_DELETE_EVENT)
public class SupplierSkuDeleteBiConsumer extends AbstractMessageMQPushConsumer<BiSkuChangeEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSkuChangeEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供应商 SKU 删除消费, accountId: {}, spuId: {}, skuIdList: {}",
                message.getAccountId(), message.getSpuId(), message.getSkuIdList());
        supplierEventDomain.onSkuDelete(message.getAccountId(), message.getSpuId(), message.getSkuIdList(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
