package com.newzkl.platform.plugin.notification.infrastructure.gateway;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.infrastructure.gateway.BlockchainMQProducer;
import com.newzkl.platform.plugin.notification.domain.service.DynamicDomain;
import com.newzkl.platform.plugin.notification.model.event.DynamicOnChainEvent;
import com.newzkl.platform.plugin.notification.model.event.DynamicVerifyEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.common.message.Message;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 智能可信动态装饰器生产者
 *
 * @author noah
 */
@Slf4j
@Primary
@Component
public class MarqueeDynamicProducer extends BlockchainMQProducer {

    private static final Set<String> DYNAMIC_TAGS = Set.of(MQ.Tag.BLOCKCHAIN_ON, MQ.Tag.BLOCKCHAIN_VERIFY);

    private final DynamicDomain dynamicDomain;

    public MarqueeDynamicProducer(EvidenceDomain evidenceDomain, DynamicDomain dynamicDomain) {
        super(evidenceDomain);
        this.dynamicDomain = dynamicDomain;
    }

    /**
     * 真实发送成功后的统一旁路写动态
     *
     * @param message    已发送的 RocketMQ 消息体
     * @param sendResult 发送结果
     */
    @Override
    public void doAfterSyncSend(Message message, SendResult sendResult) {
        String tag = message.getTags();
        if (tag == null || !DYNAMIC_TAGS.contains(tag)) {
            return;
        }
        try {
            String content = message.getBody() == null ? null : new String(message.getBody(), StandardCharsets.UTF_8);
            if (MQ.Tag.BLOCKCHAIN_ON.equals(tag)) {
                DynamicOnChainEvent event = JSONUtil.toBean(content, DynamicOnChainEvent.class);
                dynamicDomain.collectOnChain(event);
            } else {
                DynamicVerifyEvent event = JSONUtil.toBean(content, DynamicVerifyEvent.class);
                dynamicDomain.collectVerify(event);
            }
        } catch (Exception e) {
            log.warn("跑马灯动态写入失败, tag : {}, messageId : {}", tag, message.getProperty(MQEnum.LOCAL_MESSAGE_ID_KEY), e);
        }
    }
}
