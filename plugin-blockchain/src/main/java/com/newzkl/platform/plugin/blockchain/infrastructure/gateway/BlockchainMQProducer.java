package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.domain.impl.EvidenceNodeDispatcher;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 带上链钩子的 MQ 生产者
 *
 * @author noah
 */
@Slf4j
@Primary
@Component
public class BlockchainMQProducer extends AbstractMQProducer {

    private final EvidenceNodeDispatcher dispatcher;

    private final EvidenceDomain evidenceDomain;

    public BlockchainMQProducer(EvidenceNodeDispatcher dispatcher, EvidenceDomain evidenceDomain) {
        this.dispatcher = dispatcher;
        this.evidenceDomain = evidenceDomain;
    }

    /**
     * 同步发送前先经上链节点分发钩子, 再走原发送逻辑
     */
    @Override
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        for (BlockEvidenceDTO record : dispatcher.build(dto.getTag(), dto.getMessageContent())) {
            boolean inserted = evidenceDomain.preEvidence(record);
            if (!inserted) {
                log.debug("存证记录已存在(重发幂等), bizType : {}, bizNo : {}, accountType : {}",
                        record.getBizType(), record.getBizNo(), record.getAccountType());
            }
        }
        return super.syncSend(dto);
    }
}
