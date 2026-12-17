package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreFlowEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiBlockchainVerifyEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 存证核验统计消费者
 *
 * <p>消费 blockchain:verify, 驱动 {@link BlockchainEventDomain#onVerifyQueried} 平台端+供应商端双写,
 * 并经 {@link StoreFlowEventDomain#onVerify} 按渠道商存证路由门店经营数据流核验增量 (同消费组内 fan-out);
 * 通过(1)/拦截(2)同 tag 由本消费组统一订阅, result 由写入侧按码分流统计口径;
 * 幂等键为消息扩展里的 eventId, 由 BI 写入口径去重, 本类透传不判重</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.BLOCKCHAIN_VERIFY_BI_MESSAGE, tag = MQ.Tag.BLOCKCHAIN_VERIFY)
public class BlockchainVerifyBiConsumer extends AbstractMessageMQPushConsumer<BiBlockchainVerifyEvent> {

    @Autowired
    private BlockchainEventDomain blockchainEventDomain;

    @Autowired
    private StoreFlowEventDomain storeFlowEventDomain;

    @Override
    public void remoteProcess(BiBlockchainVerifyEvent message, Map<String, Object> extMap) {
        log.info("[BI] 存证核验消费, supplierId: {}, evidenceId: {}, channel: {}, result: {}",
                message.getSupplierId(), message.getEvidenceId(), message.getChannel(), message.getResult());
        String eventId = BiMessageExtUtils.eventId(extMap);
        blockchainEventDomain.onVerifyQueried(message.getSupplierId(), message.getEvidenceId(),
                message.getChannel(), message.getResult(), message.getOccurredAt(), eventId);
        storeFlowEventDomain.onVerify(message, eventId);
    }
}
