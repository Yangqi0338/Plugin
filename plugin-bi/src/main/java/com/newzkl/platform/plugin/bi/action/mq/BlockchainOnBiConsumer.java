package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainEventDomain;
import com.newzkl.platform.base.common.core.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.bi.model.event.BiBlockchainOnChainEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 存证上链成功统计消费者
 *
 * <p>消费 blockchain:on, 驱动 {@link BlockchainEventDomain#onEvidenceOnChain} 平台端+供应商端双写;
 * 幂等键为消息扩展里的 eventId, 由 BI 写入口径去重, 本类透传不判重</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.BLOCKCHAIN_ON_BI_MESSAGE, tag = MQ.Tag.BLOCKCHAIN_ON)
public class BlockchainOnBiConsumer extends AbstractMessageMQPushConsumer<BiBlockchainOnChainEvent> {

    @Autowired
    private BlockchainEventDomain blockchainEventDomain;

    @Override
    public void remoteProcess(BiBlockchainOnChainEvent message, Map<String, Object> extMap) {
        log.info("[BI] 存证上链成功消费, supplierId: {}, evidenceId: {}, bizType: {}",
                message.getSupplierId(), message.getEvidenceId(), message.getBizType());
        blockchainEventDomain.onEvidenceOnChain(message.getSupplierId(), message.getEvidenceId(),
                EvidenceBizType.of(message.getBizType()), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
