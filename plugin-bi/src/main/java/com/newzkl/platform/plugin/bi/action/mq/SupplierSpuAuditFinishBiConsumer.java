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
 * 供应商 SPU 审核完成消费者
 *
 * <p>消费通过/拒绝/终止三个 tag: 三者业务语义不同但对待审核的增量一致(均为 -1),
 * 且共用同一负载, 故由本消费者以 tag 数组统一订阅, 消费组与提交审核分开</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.GOODS_SPU_AUDIT_FINISH_BI_MESSAGE,
        tag = {MQ.Tag.GOODS_SPU_AUDIT_PASS, MQ.Tag.GOODS_SPU_AUDIT_REFUSE, MQ.Tag.GOODS_SPU_AUDIT_STOP})
public class SupplierSpuAuditFinishBiConsumer extends AbstractMessageMQPushConsumer<BiSpuAuditEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSpuAuditEvent message, Map<String, Object> extMap) {
        log.info("[BI] 供应商 SPU 审核完成消费, accountId: {}, spuId: {}, auditState: {}",
                message.getAccountId(), message.getSpuId(), message.getAuditState());
        supplierEventDomain.onSpuAuditFinished(message.getAccountId(), message.getSpuId(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
