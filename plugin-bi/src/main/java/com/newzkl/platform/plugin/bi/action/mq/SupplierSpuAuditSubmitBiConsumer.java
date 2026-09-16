package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSpuAuditEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 供应商 SPU 提交审核消费者
 *
 * <p>消费 {@code goods:spu:audit:submit}: 供应商提交商品审核后进入待审核态, 待审核 +1。
 * 归属账号由生产方随负载携带, 消费侧不反查商品域</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_SUBMIT_BI_MESSAGE, tag = MQ.Tag.GOODS_SPU_AUDIT_SUBMIT)
public class SupplierSpuAuditSubmitBiConsumer extends AbstractMessageMQPushConsumer<BiSpuAuditEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSpuAuditEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供应商 SPU 提交审核消费, accountId: {}, spuId: {}",
                message.getAccountId(), message.getSpuId());
        supplierEventDomain.onSpuAuditSubmit(message.getAccountId(), message.getSpuId(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
