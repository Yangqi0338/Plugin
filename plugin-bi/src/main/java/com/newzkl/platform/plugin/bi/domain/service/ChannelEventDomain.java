package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.time.LocalDateTime;

/**
 * 渠道商 BI 事件写入领域服务
 *
 * <p>渠道商业务事件统一入口: 写渠道宽表。复用公共写入组件 {@link BiEventWriteDomain}.</p>
 */
public interface ChannelEventDomain {

    /**
     * 渠道商订单支付成功: ChannelHomeDO.orderAmount+amount / orderCount+1(仅增不减, 支付完成口径)
     *
     * @param client     统计端
     * @param orderId    订单主键(事实单据主键, 用于明细追溯)
     * @param channelId  归属渠道商账号(该订单的渠道分销来源)
     * @param amount     支付金额
     * @param occurredAt 业务真实发生时间(支付成功时刻), 为 null 时退化为消费时间并告警
     * @param eventId    事件ID(幂等键)
     */
    void onPaySuccess(AccountEnum.Client client, Long orderId, Long channelId, Money amount,
                      LocalDateTime occurredAt, String eventId);

    /**
     * 结算分润收益: ChannelHomeDO.income +amount(增量累计今日/昨日收益)
     *
     * @param client        统计端
     * @param orderId       订单主键(事实单据主键, 用于明细追溯), 早期消息缺失时为 null
     * @param settleOrderNo 结算单据标识(订单号, 用于日志追溯)
     * @param accountId     归属渠道商账号
     * @param amount        分润金额
     * @param orderType     订单类型，用于区分会员订单与渠道商采购单
     * @param occurredAt    业务真实发生时间(分润入账时刻), 为 null 时退化为消费时间并告警
     * @param eventId       事件ID(幂等键)
     */
    void onIncome(AccountEnum.Client client, Long orderId, String settleOrderNo, Long accountId, Money amount,
                  OrderEnum.OrderType orderType, LocalDateTime occurredAt, String eventId);
}