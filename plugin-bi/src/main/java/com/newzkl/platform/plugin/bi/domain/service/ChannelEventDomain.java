package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 渠道商 BI 事件写入领域服务
 *
 * <p>MQ Consumer 统一入口: 渠道商业务事件 → 写渠道宽表。复用公共写入组件 {@link BiEventWriteDomain}.</p>
 */
public interface ChannelEventDomain {

    /** 渠道商订单支付成功: ChannelHomeDO.orderAmount+amount / orderCount+1(仅增不减, 支付完成口径) */
    void onPaySuccess(AccountEnum.Client client, Long channelId, BigDecimal amount,
                      LocalDateTime occurredAt, String eventId);

    /** 结算分润收益: ChannelHomeDO.income +amount(增量累计今日/昨日收益) */
    void onIncome(AccountEnum.Client client, Long accountId, BigDecimal amount,
                  LocalDateTime occurredAt, String eventId);
}