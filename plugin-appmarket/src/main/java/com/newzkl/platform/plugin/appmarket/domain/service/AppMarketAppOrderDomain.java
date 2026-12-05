package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;

/**
 * 应用订单领域服务
 *
 * @author noah
 */
public interface AppMarketAppOrderDomain {

    /**
     * 支付成功后匹配应用并落应用订单事实
     *
     * <p>订单归属互斥: 携带活动来源的订单只按活动应用匹配, 其余订单只按模板应用匹配;
     * 同订单 × 应用已存在时跳过落库, 匹配结果照常返回供权益步骤使用</p>
     *
     * @param event 订单商品售出事件 (支付成功)
     * @return 命中的应用订单 (含已落库与已存在), 无命中返回 null
     */
    AppMarketAppOrderDTO handlePaySuccess(OrderGoodsSoldEvent event);
}
