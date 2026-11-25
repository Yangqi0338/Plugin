package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiAiGenerateEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * AI 生成任务消费者
 *
 * <p>消费 {@code ai:generate}, 写 AiOverviewDO(调用次数 +1);
 * 生成内容数量改由完成事件消费者 {@link AiTaskFinishBiConsumer} 按成功生成结果累计;
 * 幂等键取任务号, 同一任务重复投递由宽表事件ID唯一键挡住</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.AI_GENERATE_BI_MESSAGE, tag = MQ.Tag.AI_GENERATE_EVENT)
public class AiGenerateBiConsumer extends AbstractMessageMQPushConsumer<BiAiGenerateEvent> {

    @Autowired
    private AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiAiGenerateEvent message, Map<String, Object> extMap) {
        log.info("BI AI 生成任务消费, bizType: {}, taskNo: {}, accountId: {}",
                message.getBizType(), message.getTaskNo(), message.getAccountId());
        adminEventDomain.onAiGenerate(message.getAccountId(), message.getTaskNo(), message.getOccurredAt());
    }
}
