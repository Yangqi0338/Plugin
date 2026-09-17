package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.common.ddd.model.enums.finance.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelOrderCountApi;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private OrderFacade orderFacade;

    @Override
    public Map<OrderEnum.State, Long> countOrderByState(Long accountId, Collection<OrderEnum.State> orderStates) {
        return orderFacade.countOrderByState(accountId, orderStates);
    }

    @Override
    public Map<RefundEnum.State, Long> countRefundByState(Long accountId, Collection<RefundEnum.State> refundStates) {
        return orderFacade.countRefundByState(accountId, refundStates);
    }
}