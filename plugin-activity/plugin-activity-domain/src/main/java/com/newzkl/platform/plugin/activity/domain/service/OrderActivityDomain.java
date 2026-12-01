package com.newzkl.platform.plugin.activity.domain.service;

import com.newzkl.platform.plugin.activity.model.dto.OrderActivityDTO;

import java.util.List;

/**
 * 活动订单关联领域服务
 *
 * @author noah
 */
public interface OrderActivityDomain {

    /**
     * 绑定订单活动关联数据 (幂等)
     *
     * <p>订单落库后同事务内调用; 同 orderId 已存在记录时跳过, 不抛异常</p>
     *
     * @param dto 关联数据
     */
    void bind(OrderActivityDTO dto);

    /**
     * 按订单 ID 集批量查关联数据
     *
     * @param orderIds 订单ID集, 空集合返回空集
     * @return 关联数据列表, 无记录返回空列表
     */
    List<OrderActivityDTO> listByOrderIds(List<Long> orderIds);
}
