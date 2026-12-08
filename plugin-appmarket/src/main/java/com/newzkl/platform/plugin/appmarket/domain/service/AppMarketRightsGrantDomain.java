package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;

/**
 * 权益发放领域服务
 *
 * <p>支付完成后按应用权益配置发放: 仅活动类应用参与, 多选权益逐项发放, 已持有跳过,
 * 数字门店先判门店再显式开户; 发放失败抛出由事件重投重试, 台账唯一键保证幂等</p>
 *
 * @author noah
 */
public interface AppMarketRightsGrantDomain {

    /**
     * 按应用订单发放权益
     *
     * @param appOrder 命中的应用订单 (活动类来源行)
     * @return 本次产生至少一个新授予返回 true, 未配置权益/全部已持有/永久性失败跳过返回 false
     */
    boolean issue(AppMarketAppOrderDTO appOrder);
}
