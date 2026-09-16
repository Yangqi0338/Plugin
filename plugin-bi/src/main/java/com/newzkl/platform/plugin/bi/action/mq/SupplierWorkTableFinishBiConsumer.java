package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSpuWorkTableEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * SPU 变更工单审核终结消费者
 *
 * <p>消费 {@code audit:worktable:finish}: 工单被通过/未通过/终止(三者对下游算法一致, 共用一个 tag) →
 * 该供应商「待审核工单」-1</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.AUDIT_WORKTABLE_FINISH_BI_MESSAGE, tag = MQ.Tag.AUDIT_WORKTABLE_FINISH)
public class SupplierWorkTableFinishBiConsumer extends AbstractMessageMQPushConsumer<BiSpuWorkTableEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSpuWorkTableEvent message, Map<String, Object> extMap) {
        log.info("[BI] 工单审核终结消费, accountId: {}, workTableId: {}, auditState: {}",
                message.getAccountId(), message.getWorkTableId(), message.getAuditState());
        supplierEventDomain.onWorkTableFinish(message.getAccountId(), message.getWorkTableId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
