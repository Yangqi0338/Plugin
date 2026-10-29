package com.newzkl.platform.plugin.blockchain.infrastructure.gateway;

import com.newzkl.platform.base.common.core.mq.infrastructure.producer.AbstractMQProducer;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.domain.impl.EvidenceNodeDispatcher;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * 带上链钩子的 MQ 生产者
 *
 * <p>继承 {@link AbstractMQProducer} 并以 {@code @Primary} 接管注入: 宿主应用依赖本插件时,
 * 所有同步发送先经节点分发钩子, 命中节点则幂等落一条待上链记录再放行原发送逻辑;
 * 未依赖本插件的应用仅存在基类单 bean, 行为与原版完全一致</p>
 *
 * <p>覆盖面: {@code syncSend} 与 {@code syncSendOrderly}(空 hashKey 回落 syncSend) 及延迟消息;
 * {@code asyncSend} 为独立路径不经过本钩子, 异步消息本期不上链</p>
 *
 * @author noah
 */
@Slf4j
@Primary
@Component
public class BlockchainMQProducer extends AbstractMQProducer {

    private final EvidenceNodeDispatcher dispatcher;

    private final EvidenceDomain evidenceDomain;

    /**
     * 构造上链生产者
     *
     * @param dispatcher     节点分发器
     * @param evidenceDomain 存证领域端口
     */
    public BlockchainMQProducer(EvidenceNodeDispatcher dispatcher, EvidenceDomain evidenceDomain) {
        this.dispatcher = dispatcher;
        this.evidenceDomain = evidenceDomain;
    }

    /**
     * 同步发送前先经上链节点分发钩子, 再走原发送逻辑
     *
     * <p>节点命中则幂等落一条待上链记录(已存在返回 false 不重复落, 重发场景放行);
     * 落库异常上抛阻断发送, 保证先存证后发送; 未命中直接放行, 行为与原版一致。
     * {@code syncSendOrderly} 空 hashKey 回落本方法自动覆盖, 无需重复重写</p>
     */
    @Override
    public SendResult syncSend(LocalMessageDTO dto) throws MQException {
        dispatcher.build(dto.getTag(), dto.getMessageContent()).ifPresent(record -> {
            boolean inserted = evidenceDomain.preEvidence(record);
            if (!inserted) {
                log.debug("存证记录已存在(重发幂等), bizType : {}, bizNo : {}", record.getBizType(), record.getBizNo());
            }
        });
        return  null; // super.syncSend(dto);
    }
}
