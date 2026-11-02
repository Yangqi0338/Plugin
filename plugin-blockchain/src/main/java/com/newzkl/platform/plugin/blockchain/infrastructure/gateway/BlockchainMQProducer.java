package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 带上链钩子的 MQ 生产者
 *
 * <p>两条有意为之的语义, 改动前先确认:</p>
 * <p>1. {@code @Primary} 全局钩子: 本类覆盖平台默认生产者, 全应用的同步发送都会经过上链钩子;
 * 钩子只对区块链相关事件键有实际动作, 其余 tag 由领域侧快速放行。发送失败时存证记录已落 WAIT,
 * 定时任务会照常推进上链 (业务事实已发生, 存证不随消息发送失败回滚)。</p>
 * <p>2. 隐性运行时环: 本钩子 → 领域 → MQUtil.send(上链成功/核验事件) → 回到本生产者;
 * {@code BLOCKCHAIN_ON}/{@code BLOCKCHAIN_VERIFY} 事件键无节点 handler, 钩子快速返回不会死循环,
 * <b>禁止为这两个事件键注册 {@code EvidenceNodeHandler}</b></p>
 *
 * @author noah
 */
@Slf4j
@Primary
@Component
public class BlockchainMQProducer extends AbstractMQProducer {

    private final EvidenceDomain evidenceDomain;

    public BlockchainMQProducer(EvidenceDomain evidenceDomain) {
        this.evidenceDomain = evidenceDomain;
    }

    /**
     * 同步发送前先经领域上链钩子 (分发组装+幂等落库), 再走原发送逻辑
     */
    @Override
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        return super.syncSend(dto);
    }
}
