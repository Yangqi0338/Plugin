package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;

import java.util.List;

/**
 * 应用订单领域服务
 *
 * @author noah
 */
public interface AppMarketAppOrderDomain {

    /**
     * 支付成功后匹配应用并落应用订单事实
     *
     * <p>活动类按来源应用直查且要求商品全命中, 模板类按订单商品反查且仅计命中行;
     * 同订单 × 应用已存在时跳过落库, 匹配结果照常返回供权益步骤使用</p>
     *
     * @param event 订单商品售出事件 (支付成功)
     * @return 命中的应用订单列表 (含已落库与已存在), 无命中返回空列表
     */
    List<AppMarketAppOrderDTO> handlePaySuccess(OrderGoodsSoldEvent event);
}
