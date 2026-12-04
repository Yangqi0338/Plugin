package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;

/**
 * 应用订单仓储
 *
 * @author noah
 */
public interface AppMarketAppOrderRepository {

    /**
     * 判断订单 × 应用是否已有应用订单
     *
     * @param orderId 订单主键
     * @param appId 应用ID
     * @return 已存在返回 true
     */
    boolean exists(Long orderId, Long appId);

    /**
     * 新增应用订单
     *
     * @param appOrder 应用订单
     * @return 新记录主键
     */
    Long save(AppMarketAppOrderDTO appOrder);
}
