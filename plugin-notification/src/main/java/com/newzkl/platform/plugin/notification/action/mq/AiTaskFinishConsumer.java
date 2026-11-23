package com.newzkl.platform.plugin.notification.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.notification.domain.service.DynamicDomain;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 跑马灯 AI 任务完成消费者
 *
 * <p>消费 {@code ai:task:finish}(biz-ai 任务成功时点投递), 经 {@code DynamicDomain.collectAi}
 * 按场景映射落动态行; 幂等键取任务号, 同一任务重复投递由动态唯一键挡住</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.AI_TASK_FINISH_MESSAGE, tag = MQ.Tag.AI_TASK_FINISH_EVENT)
public class AiTaskFinishConsumer extends AbstractMessageMQPushConsumer<AiTaskFinishEvent> {

    @Autowired
    private DynamicDomain dynamicDomain;

    @Override
    public void remoteProcess(AiTaskFinishEvent message, Map<String, Object> extMap) {
        log.info("跑马灯 AI 任务完成消费, scene: {}, taskNo: {}, accountId: {}",
                message.getScene(), message.getTaskNo(), message.getAccountId());
        dynamicDomain.collectAi(message);
    }
}
