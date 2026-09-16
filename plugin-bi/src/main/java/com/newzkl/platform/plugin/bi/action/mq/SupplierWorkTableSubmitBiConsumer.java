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
 * SPU 变更工单提交消费者
 *
 * <p>消费 {@code audit:worktable:submit}: 供应商提交商品变更工单(落库为待审核) →
 * 该供应商「待审核工单」+1。归属账号(工单申请人)由生产方随负载携带, 消费侧不反查商品域</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.AUDIT_WORKTABLE_SUBMIT_BI_MESSAGE, tag = MQ.Tag.AUDIT_WORKTABLE_SUBMIT)
public class SupplierWorkTableSubmitBiConsumer extends AbstractMessageMQPushConsumer<BiSpuWorkTableEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSpuWorkTableEvent message, Map<String, Object> extMap) {
        log.info("[BI] 工单提交消费, accountId: {}, workTableId: {}, spuId: {}",
                message.getAccountId(), message.getWorkTableId(), message.getSpuId());
        supplierEventDomain.onWorkTableSubmit(message.getAccountId(), message.getWorkTableId(),
                message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
