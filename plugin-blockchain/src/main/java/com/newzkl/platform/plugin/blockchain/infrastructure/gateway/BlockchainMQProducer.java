package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 带上链钩子的 MQ 生产者
 *
 * <p>跑马灯装饰器(notification 插件)装配时本类 bean 退位, 主 bean 由装饰器承担;
 * 未装配时本类是唯一 {@code @Primary} 候选, 兜住 {@code AbstractMQProducer}
 * 基类 bean 之外的全部按类型注入</p>
 *
 * @author noah
 */
@Slf4j
@Primary
@Component
@ConditionalOnMissingClass("com.newzkl.platform.plugin.notification.dynamic.infrastructure.gateway.MarqueeDynamicProducer")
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

    /**
     * 顺序发送前先经领域上链钩子, 再走原发送逻辑
     *
     * <p>hashKey 为空时父类会回落到 {@code syncSend} —— 此处直接委托本类
     * {@code syncSend} (已带钩子), 避免先钩子再 {@code super} 经虚调用二次进钩子</p>
     */
    @Override
    public SendResult syncSendOrderly(LocalMessageDTO dto, String hashKey) throws MQException {
        if (StrUtil.isEmpty(hashKey)) {
            return syncSend(dto);
        }
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        return super.syncSendOrderly(dto, hashKey);
    }

    /**
     * 异步发送前先经领域上链钩子, 再走原发送逻辑
     */
    @Override
    public void asyncSend(LocalMessageDTO dto, SendCallback sendCallback) throws MQException {
        evidenceDomain.interceptMessageSend(dto.getTag(), dto.getMessageContent());
        super.asyncSend(dto, sendCallback);
    }
}
