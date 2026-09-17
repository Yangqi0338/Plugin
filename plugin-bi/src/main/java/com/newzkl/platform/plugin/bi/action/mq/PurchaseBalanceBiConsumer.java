package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.ChannelEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiPurchaseBalanceChangeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 采购金余额变动消费者
 *
 * <p>消费 {@code PURSE_PURCHASE_BALANCE}(渠道客户采购金余额 ±diff), 按 accountId 归属渠道商
 * 写 ChannelHomeDO.purchaseBalance(累加还原当前余额)。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.PURSE_PURCHASE_BALANCE_BI_MESSAGE, tag = MQ.Tag.PURSE_PURCHASE_BALANCE)
public class PurchaseBalanceBiConsumer extends AbstractMessageMQPushConsumer<BiPurchaseBalanceChangeEvent> {

    @Autowired
    private ChannelEventDomain channelEventDomain;

    @Override
    public void remoteProcess(BiPurchaseBalanceChangeEvent message, Map<String, Object> extMap) {
        log.info("BI 采购金余额变动消费, accountId: {}, delta: {}", message.getAccountId(), message.getDelta());
        channelEventDomain.onPurchaseBalanceChange(AccountEnum.Client.CHANNEL, message.getAccountId(),
                message.getDelta(), message.getOccurredAt(), BiMessageExtUtils.eventId(extMap));
    }
}