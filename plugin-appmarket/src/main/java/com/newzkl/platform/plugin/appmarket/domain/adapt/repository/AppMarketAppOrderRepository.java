package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;

import java.util.List;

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

    /**
     * 查询订单下待结算的应用订单
     *
     * @param orderId 订单主键
     * @return 待结算应用订单列表, 无则空列表
     */
    List<AppMarketAppOrderDTO> listPendingByOrderId(Long orderId);

    /**
     * 判断订单是否已有应用订单
     *
     * @param orderId 订单主键
     * @return 已存在返回 true
     */
    boolean existsByOrderId(Long orderId);

    /**
     * 条件推进应用订单为已结算
     *
     * @param id 应用订单主键
     * @return 本次推进成功返回 true, 已结算返回 false
     */
    boolean markSettled(Long id);
}
