package com.newzkl.platform.plugin.bi.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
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
    public void onPaySuccess(AccountEnum.Client client, Long channelId, BigDecimal amount,
                             LocalDateTime occurredAt, String eventId) {
        if (channelId == null) {
            log.warn("[BI][channel] 支付成功事件缺渠道商归属, 跳过 amount={} eventId={}", amount, eventId);
            return;
        }
        ChannelHomeDO home = new ChannelHomeDO();
        home.setOrderAmount(amount);
        home.setOrderCount(1);
        eventWriteDomain.write(home, client, channelId, BiEventType.CHANNEL_ORDER_PAY, occurredAt, eventId);
        log.info("[BI] 渠道商订单支付成功: channelId={}, orderAmount+{}, orderCount+1", channelId, amount);
    }

    /** 渠道商采购金余额变动: 余额 ±delta 归属到该渠道商(累加还原当前余额) */
    @Override
    public void onPurchaseBalanceChange(AccountEnum.Client client, Long accountId, BigDecimal delta,
                                        LocalDateTime occurredAt, String eventId) {
        if (accountId == null) {
            log.warn("[BI][channel] 采购金余额变动缺归属账户, 跳过 delta={} eventId={}", delta, eventId);
            return;
        }
        ChannelHomeDO home = new ChannelHomeDO();
        home.setPurchaseBalance(delta);
        eventWriteDomain.write(home, client, accountId, BiEventType.CHANNEL_PURCHASE_BALANCE, occurredAt, eventId);
        log.info("[BI] 渠道商采购金余额变动: accountId={}, delta={}", accountId, delta);
    }
}