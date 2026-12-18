package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.event.BiBlockchainVerifyEvent;
import com.newzkl.platform.plugin.bi.model.event.BiGoodsCollectEvent;
import com.newzkl.platform.plugin.bi.model.event.BiLogisticsSignedEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderDeliveryDoneEvent;
import com.newzkl.platform.plugin.bi.model.event.BiOrderGoodsSoldEvent;
import com.newzkl.platform.plugin.bi.model.event.BiSettleDoneEvent;

/**
 * 门店经营数据流 BI 事件领域服务
 *
 * <p>交易/履约/收藏/核验事件的门店维度增量统一落渠道商门店流量宽表(StoreFlowDO),
 * 主体隔离 = 归属渠道商 user_id + 门店 store_id 双维度; 消费侧零反查, 归属缺失告警跳过</p>
 */
public interface StoreFlowEventDomain {

    /**
     * 商品收藏成功: 门店维度 +1 (只加不减, 取消收藏不投递)
     *
     * @param event   收藏事件
     * @param eventId 事件ID(幂等键)
     */
    void onCollect(BiGoodsCollectEvent event, String eventId);

    /**
     * 订单支付成功: 订单归属门店维度 +1
     *
     * @param event   订单商品售出事件
     * @param eventId 事件ID(幂等键)
     */
    void onOrderPay(BiOrderGoodsSoldEvent event, String eventId);

    /**
     * 全部发货完成: 订单归属门店维度 +1
     *
     * @param event   发货完成事件
     * @param eventId 事件ID(幂等键)
     */
    void onDeliver(BiOrderDeliveryDoneEvent event, String eventId);

    /**
     * 物流签收: 订单归属门店维度 +1 (逐包裹一条)
     *
     * @param event   物流签收事件
     * @param eventId 事件ID(幂等键)
     */
    void onSigned(BiLogisticsSignedEvent event, String eventId);

    /**
     * 结算入账: 按结算单涉及门店逐门店 fan-out +1 (同表多行 eventId 追加门店段)
     *
     * @param event   结算完成事件
     * @param eventId 事件ID(幂等键)
     */
    void onSettle(BiSettleDoneEvent event, String eventId);

    /**
     * 存证核验: 存证归属门店维度 +1 (非门店维度存证落渠道商级行, 65 号先例)
     *
     * @param event   核验事件
     * @param eventId 事件ID(幂等键)
     */
    void onVerify(BiBlockchainVerifyEvent event, String eventId);
}
