package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQTransactionProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 带上链钩子的 MQ 事务生产者
 */
@Slf4j
@Primary
@Component
public class BlockchainMQTransactionProducer extends AbstractMQTransactionProducer {

    private final EvidenceDomain evidenceDomain;

    public BlockchainMQTransactionProducer(AbstractMQProducer producer, EvidenceDomain evidenceDomain) {
        super(producer);
        this.evidenceDomain = evidenceDomain;
    }

    /**
     * 事务内同步发送前先经领域上链钩子 (分发组装+幂等落库), 再走原登记/提交后投递逻辑
     */
    @Override
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        return super.syncSend(dto);
    }

    /**
     * 事务内顺序同步发送前先经领域上链钩子, 再走原登记/提交后投递逻辑
     */
    @Override
    public SendResult syncSendOrderly(LocalMessageDTO dto, String hashKey) throws MQException {
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        return super.syncSendOrderly(dto, hashKey);
    }

    /**
     * 事务内异步发送前先经领域上链钩子, 再走原登记/提交后投递逻辑
     */
    @Override
    public void asyncSend(LocalMessageDTO dto, SendCallback sendCallback) throws MQException {
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        super.asyncSend(dto, sendCallback);
    }
}
