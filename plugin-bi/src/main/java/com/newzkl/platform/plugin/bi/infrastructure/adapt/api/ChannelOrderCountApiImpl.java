package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelOrderCountApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 渠道商订单计数出站端口实现
 *
 * <p>直查订单/售后域仓储, 按归属渠道商与状态批量计数</p>
 */
@Component
@RequiredArgsConstructor
public class ChannelOrderCountApiImpl implements ChannelOrderCountApi {

    private final OrderRepository orderRepository;

    private final RefundRepository refundRepository;

    @Override
    public Map<OrderEnum.State, Long> countOrderByState(Long accountId, Collection<OrderEnum.State> orderStates) {
        Map<OrderEnum.State, Long> result = new LinkedHashMap<>();
        if (accountId == null || CollUtil.isEmpty(orderStates)) {
            return result;
        }
        for (OrderEnum.State state : orderStates) {
            OrderQuery query = new OrderQuery();
            query.setChannelId(accountId);
            query.setOrderState(state);
            Integer count = orderRepository.orderCount(query);
            result.put(state, count == null ? 0L : count.longValue());
        }
        return result;
    }

    @Override
    public Map<RefundEnum.State, Long> countRefundByState(Long accountId, Collection<RefundEnum.State> refundStates) {
        Map<RefundEnum.State, Long> result = new LinkedHashMap<>();
        if (accountId == null || CollUtil.isEmpty(refundStates)) {
            return result;
        }
        for (RefundEnum.State state : refundStates) {
            RefundQuery query = new RefundQuery();
            query.setChannelId(accountId);
            query.setRefundState(state);
            Integer count = refundRepository.countRefund(query);
            result.put(state, count == null ? 0L : count.longValue());
        }
        return result;
    }
}
