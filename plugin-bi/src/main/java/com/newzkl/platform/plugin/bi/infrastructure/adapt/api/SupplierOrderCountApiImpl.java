package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierOrderCountApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 供应商订单/售后计数出站端口实现
 *
 * <p>Plugin 例外: 经 POM 依赖直接调用 Base 订单域仓储(不经 facade), 按供应商账号对订单/售后事实表计数</p>
 */
@Component
@RequiredArgsConstructor
public class SupplierOrderCountApiImpl implements SupplierOrderCountApi {

    /** 售后中状态集(枚举约定: 售后中 code &gt;= 0 且 &lt; 10) */
    private static final List<RefundEnum.State> REFUNDING_STATES = List.of(RefundEnum.State.SUPPLIER_WAIT);

    private final OrderRepository orderRepository;

    private final RefundRepository refundRepository;

    @Override
    public int countWaitDelivery(Long supplierId) {
        if (supplierId == null) {
            return 0;
        }
        OrderQuery query = new OrderQuery();
        query.setSupplierId(supplierId);
        query.setOrderState(OrderEnum.State.WAIT_DELIVERY);
        Integer count = orderRepository.orderCount(query);
        return count == null ? 0 : count;
    }

    @Override
    public int countAfterSale(Long supplierId) {
        if (supplierId == null) {
            return 0;
        }
        RefundQuery query = new RefundQuery();
        query.setSupplierId(supplierId);
        query.setRefundStateList(REFUNDING_STATES);
        Integer count = refundRepository.countRefund(query);
        return count == null ? 0 : count;
    }
}
