package com.newzkl.platform.plugin.bi.action.mq;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.ChannelEventDomain;
import com.newzkl.platform.plugin.bi.model.event.BiChannelIncomeEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 渠道商结算分润收益消费者
 *
 * <p>消费 {@code FINANCE_CHANNEL_INCOME}(渠道商结算分润入账), 按 accountId 归属渠道商
 * 写 ChannelHomeDO.income(增量累计今日/昨日收益)。</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.FINANCE_CHANNEL_INCOME_BI_MESSAGE, tag = MQ.Tag.FINANCE_CHANNEL_INCOME)
public class ChannelIncomeBiConsumer extends AbstractMessageMQPushConsumer<BiChannelIncomeEvent> {

    @Autowired
    private ChannelEventDomain channelEventDomain;

    @Override
    public void remoteProcess(BiChannelIncomeEvent message, Map<String, Object> extMap) {
        log.info("BI 渠道商分润收益消费, accountId: {}, orderId: {}, settleOrderNo: {}, amount: {}",
                message.getAccountId(), message.getOrderId(), message.getSettleOrderNo(), message.getAmount());
        channelEventDomain.onIncome(AccountEnum.Client.CHANNEL, message.getOrderId(), message.getSettleOrderNo(),
                message.getAccountId(), message.getAmount(), message.getOrderType(), message.getOccurredAt(),
                BiMessageExtUtils.eventId(extMap));
    }
}