package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.AdminEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiStoreOpenedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 门店开业消费者: 记录门店历史存量事实
 */
@Slf4j
@Component
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.STORE_OPENED_BI_MESSAGE, tag = MQ.Tag.STORE_OPENED)
public class StoreOpenedBiConsumer extends AbstractMessageMQPushConsumer<BiStoreOpenedEvent> {

    private final AdminEventDomain adminEventDomain;

    @Override
    public void remoteProcess(BiStoreOpenedEvent message, Map<String, Object> extMap) {
        if (message == null || message.getStoreId() == null) {
            log.warn("[BI] 门店开业事件缺少门店主键, 跳过");
            return;
        }
        adminEventDomain.onStoreOpened(AccountEnum.Client.ADMIN, message.getStoreId(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}
