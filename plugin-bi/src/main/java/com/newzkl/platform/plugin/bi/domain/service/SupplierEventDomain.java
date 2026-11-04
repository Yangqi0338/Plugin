package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.event.BiGoodsBehaviorEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiRefundPassEvent;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;

/**
 * 供应商工作台 BI 事件领域服务
 *
 * <p>按最终方案 fan-out 五组宽表: 支付成功写交易/商品销售/UV, 退款写交易/商品销售,
 * 全部发货完成写交易供货订单, 结算写实际入账金额, 访问/点击写流量/UV。消费侧零反查。</p>
 */
public interface SupplierEventDomain {

    /**
     * 支付成功: 写交易支付行、商品销售明细行、买家 UV
     *
     * @param event   支付成功事件
     * @param eventId 事件ID(幂等键)
     */
    void onOrderPaySuccess(BiOrderGoodsSoldEvent event, String eventId);

    /**
     * 退款成功: 写交易退款行与商品销售退款明细行
     *
     * @param event   退款成功事件
     * @param eventId 事件ID(幂等键)
     */
    void onOrderRefundSuccess(BiRefundPassEvent event, String eventId);

    /**
     * 全部发货完成: 写交易供货订单行
     *
     * @param event   发货完成事件
     * @param eventId 事件ID(幂等键)
     */
    void onOrderDelivered(BiOrderDeliveryDoneEvent event, String eventId);

    /**
     * 结算实际入账: 按结算单写一行实际到收益账户金额
     *
     * @param event   结算完成事件
     * @param eventId 事件ID(幂等键)
     */
    void onSettlement(BiSettleDoneEvent event, String eventId);

    /**
     * 商品访问/点击: 写流量表与 UV 表
     *
     * @param event   行为事件
     * @param eventId 事件ID(幂等键)
     */
    void onGoodsBehavior(BiGoodsBehaviorEvent event, String eventId);
}
