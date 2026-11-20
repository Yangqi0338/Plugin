package com.newzkl.platform.plugin.notification.dynamic.infrastructure.gateway;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.infrastructure.gateway.BlockchainMQProducer;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicDomain;
import com.newzkl.platform.plugin.notification.dynamic.model.event.DynamicOnChainEvent;
import com.newzkl.platform.plugin.notification.dynamic.model.event.DynamicVerifyEvent;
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
 * <p>继承上链钩子生产者, 保住 {@code BlockchainMQProducer#syncSend} 发送前的
 * {@code interceptMessageSend} 上链钩子链路;
 * 覆写发送成功钩子 {@code doAfterSyncSend}, 命中动态事件 tag 时旁路写动态:
 * 同步/顺序/异步与事务消息(提交后投递)、补偿任务重发的真实发送成功点全部收敛于此,
 * 发送失败不触发, 留给补偿任务重发成功后补写;
 * 写入走域服务独立事务(REQUIRES_NEW) + 异常自兜, 不影响 MQ 发送主链路;
 * 本类装配时是全应用唯一 {@code @Primary} 的 {@code AbstractMQProducer},
 * 拔除本插件后由 {@code BlockchainMQProducer} 的 {@code @Primary} 兜底</p>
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
     * <p>调用点均为发送成功之后: 事务路径在事务提交后的投递回调中, 业务事务已结束,
     * 域服务 REQUIRES_NEW 独立事务直接执行, 不再二次挂事务回调;
     * 上链钩子(发送前)由父类 {@code syncSend} 覆写承担, 与本钩子(发送成功后)前后衔接互不干扰</p>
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
