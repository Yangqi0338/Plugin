package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiAiTaskFinishEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * AI 任务完成消费者
 *
 * <p>消费 {@code ai:task:finish}, 按成功数量写 AiOverviewDO 生成内容数量;
 * 幂等键由完成事件任务号推导, 同一任务或批次重复投递只累计一次</p>
 */
@Slf4j
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.AI_TASK_FINISH_BI_MESSAGE, tag = MQ.Tag.AI_TASK_FINISH_EVENT)
public class AiTaskFinishBiConsumer extends AbstractMessageMQPushConsumer<BiAiTaskFinishEvent> {

    private final AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiAiTaskFinishEvent message, Map<String, Object> extMap) {
        log.info("BI AI 任务完成消费, scene: {}, taskNo: {}, quantity: {}",
                message.getScene(), message.getTaskNo(), message.getQuantity());
        adminEventDomain.onAiTaskFinish(message.getAccountId(), message.getScene(), message.getQuantity(),
                message.getTaskNo(), message.getFinishTime());
    }
}
