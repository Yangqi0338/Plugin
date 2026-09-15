package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 结算完成消费者
 *
 * <p>消费 {@code order:settle:done}: 按供应商生成结算单 → 该供应商「本月结算金额」+结算金额。
 * 生产端逐供应商投递(金额单位=分), 消费侧换算为元后累加</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.ORDER_SETTLE_DONE_BI_MESSAGE, tag = MQ.Tag.ORDER_SETTLE_DONE)
public class SupplierSettleDoneBiConsumer extends AbstractMessageMQPushConsumer<BiSettleDoneEvent> {

    @Autowired
    private SupplierEventDomain supplierEventDomain;

    @Override
    public void remoteProcess(BiSettleDoneEvent message, Map<String, Object> extMap) {
        log.info("[BI] 结算完成消费, supplierId: {}, settleRecordId: {}, settleCent: {}",
                message.getSupplierId(), message.getSettleRecordId(), message.getSettleCent());
        supplierEventDomain.onSettleDone(message.getSupplierId(), message.getSettleRecordId(),
                message.getSettleCent(), message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}
