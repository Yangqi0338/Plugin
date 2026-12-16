package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelTradeTrendDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 渠道商 BI 事件写入服务
 *
 * <p>订单支付成功事件归属渠道商后写渠道宽表; 归属缺失(无渠道分销来源)时告警跳过。口径 = 支付完成,
 * 非下单。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelEventDomainImpl implements ChannelEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    /** 渠道商订单支付成功: 订单金额/订单数归属到该渠道商(orderAmount +amount / orderCount +1) */
    @Override
    public void onPaySuccess(AccountEnum.Client client, Long orderId, Long channelId, Money amount,
                             LocalDateTime occurredAt, String eventId) {
        if (channelId == null) {
            log.warn("[BI][channel] 支付成功事件缺渠道商归属, 跳过 amount={} eventId={}", amount, eventId);
            return;
        }
        ChannelHomeDO home = new ChannelHomeDO();
        home.setOrderAmount(amount);
        home.setOrderCount(1);
        eventWriteDomain.write(home, client, channelId, orderId, BiEventType.CHANNEL_ORDER_PAY, occurredAt, eventId);

        // 交易走势(按业务日期逐日): 销售额/订单数归属到该渠道商
        LocalDate businessDay = occurredAt != null ? occurredAt.toLocalDate() : LocalDate.now();
        ChannelTradeTrendDO trend = new ChannelTradeTrendDO();
        trend.setTrendDate(businessDay.toString());
        trend.setSalesAmount(amount);
        trend.setOrderCount(1);
        eventWriteDomain.write(trend, client, channelId, orderId, BiEventType.CHANNEL_ORDER_PAY, occurredAt, eventId);

        log.info("[BI] 渠道商订单支付成功: orderId={}, channelId={}, orderAmount+{}, orderCount+1, trendDate={}",
                orderId, channelId, amount, businessDay);
    }

    /** 渠道商结算分润收益: 收益 +amount 归属到该渠道商(增量累计今日/昨日收益) */
    @Override
    public void onIncome(AccountEnum.Client client, Long orderId, String settleOrderNo, Long accountId, Money amount,
                         OrderEnum.OrderType orderType, LocalDateTime occurredAt, String eventId) {
        if (accountId == null) {
            log.warn("[BI][channel] 分润收益事件缺渠道商归属, 跳过 amount={} eventId={}", amount, eventId);
            return;
        }
        ChannelHomeDO home = new ChannelHomeDO();
        home.setIncome(amount);
        home.setMemberOrder(orderType == OrderEnum.OrderType.MEMBER);
        eventWriteDomain.write(home, client, accountId, orderId, BiEventType.CHANNEL_INCOME, occurredAt, eventId);
        log.info("[BI] 渠道商分润收益: accountId={}, orderId={}, settleOrderNo={}, income+{}",
                accountId, orderId, settleOrderNo, amount);
    }
}