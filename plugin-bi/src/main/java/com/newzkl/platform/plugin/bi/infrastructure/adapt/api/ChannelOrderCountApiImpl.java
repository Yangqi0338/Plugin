package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateCountRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.RefundStateCountRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelOrderCountApi;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;

/**
 * 渠道商订单计数出站端口实现
 *
 * <p>经订单域 {@link OrderFacade}(基础层实现) 按归属渠道商对订单/退款状态批量计数</p>
 */
@Component
public class ChannelOrderCountApiImpl implements ChannelOrderCountApi {

    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public Map<OrderEnum.State, Long> countOrderByState(Long accountId, Collection<OrderEnum.State> orderStates) {
        return orderFacade.countOrderByState(OrderStateCountRpcQuery.of(accountId, orderStates));
    }

    @Override
    public Map<RefundEnum.State, Long> countRefundByState(Long accountId, Collection<RefundEnum.State> refundStates) {
        return orderFacade.countRefundByState(RefundStateCountRpcQuery.of(accountId, refundStates));
    }
}