package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.finance.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.util.Collection;
import java.util.Map;

/**
 * 渠道商订单计数出站端口 (outbound port)
 *
 * <p>按归属渠道商对指定订单/退款状态批量计数: 消费侧(应用)只见本端口, 由基础设施层经订单域 facade 实现</p>
 */
public interface ChannelOrderCountApi {

    /** 按订单状态批量计数(归属渠道商), 状态集为空或账号为空返回空 Map, 未命中计 0 */
    Map<OrderEnum.State, Long> countOrderByState(Long accountId, Collection<OrderEnum.State> orderStates);

    /** 按退款状态批量计数(归属渠道商), 状态集为空或账号为空返回空 Map, 未命中计 0 */
    Map<RefundEnum.State, Long> countRefundByState(Long accountId, Collection<RefundEnum.State> refundStates);
}