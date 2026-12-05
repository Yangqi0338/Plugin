package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.SettleRecordOrderRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketOrderApi;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单域出站端口实现
 *
 * @author noah
 */
@Service("appMarketOrderApi")
public class AppMarketOrderApiImpl implements AppMarketOrderApi {

    @RpcReference
    private OrderFacade orderFacade;

    /**
     * 按结算单主键反查订单主键集
     *
     * @param settleRecordId 结算单主键
     * @return 订单主键集, 无归属订单返回空列表
     */
    @Override
    public List<Long> orderIdsBySettleRecord(Long settleRecordId) {
        return orderFacade.orderIdsBySettleRecord(SettleRecordOrderRpcQuery.of(settleRecordId));
    }
}
