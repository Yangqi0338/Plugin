package com.newzkl.platform.plugin.activity.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.plugin.activity.model.dto.CciCommissionOrderDTO;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderCommissionRpcRes;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.PurchasedStoreGoodsRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.SettleRecordOrderRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 订单域出站端口实现 (调用 biz-order 域)
 *
 * @author noah
 */
@Service("marketOrderApi")
public class OrderApiImpl implements OrderApi {

    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public CciCommissionOrderDTO commissionBase(Long orderId) {
        if (orderId == null) {
            return null;
        }
        OrderCommissionRpcRes res = orderFacade.orderCommissionBase(OrderIdRpcQuery.of(List.of(orderId)));
        if (res == null) {
            return null;
        }
        CciCommissionOrderDTO dto = new CciCommissionOrderDTO();
        dto.setOrderId(res.getOrderId());
        dto.setOrderNo(res.getOrderNo());
        dto.setReporterAccountId(res.getReporterAccountId());
        dto.setPayAmount(res.getPayAmount());
        dto.setBalancePayAmount(res.getBalancePayAmount());
        dto.setCciPayAmount(res.getCciPayAmount());
        dto.setExtColumn1(res.getExtColumn1());
        dto.setActivityId(res.getActivityId());
        dto.setSettleNode(res.getSettleNode());
        dto.setGoodsAmount(res.getGoodsAmount());
        dto.setSpuId(res.getSpuId());
        return dto;
    }

    @Override
    public List<Long> orderIdsBySettleRecord(Long settleRecordId) {
        if (settleRecordId == null) {
            return List.of();
        }
        return orderFacade.orderIdsBySettleRecord(SettleRecordOrderRpcQuery.of(settleRecordId));
    }

    @Override
    public Set<Long> purchasedStoreGoodsIds(Long accountId, List<Long> storeGoodsIdList) {
        if (accountId == null || CollUtil.isEmpty(storeGoodsIdList)) {
            return Set.of();
        }
        return orderFacade.purchasedStoreGoodsIds(
                PurchasedStoreGoodsRpcQuery.of(accountId, storeGoodsIdList.stream().filter(Objects::nonNull).toList()));
    }
}
