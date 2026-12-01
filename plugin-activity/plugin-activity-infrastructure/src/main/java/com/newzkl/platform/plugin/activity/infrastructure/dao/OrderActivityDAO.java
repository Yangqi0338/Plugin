package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.OrderActivityDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 活动订单关联 DAO
 *
 * @author noah
 */
@Mapper
public interface OrderActivityDAO extends BaseMapper<OrderActivityDO> {

    /**
     * 构建单订单关联查询条件
     *
     * @param orderId 订单ID
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<OrderActivityDO> getLw(Long orderId) {
        BaseLambdaQueryWrapper<OrderActivityDO> wrapper = new BaseLambdaQueryWrapper<>(OrderActivityDO.class);
        wrapper.eq(OrderActivityDO::getOrderId, orderId);
        return wrapper;
    }

    /**
     * 构建订单集关联查询条件
     *
     * @param orderIds 订单ID集合
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<OrderActivityDO> getLwIn(List<Long> orderIds) {
        BaseLambdaQueryWrapper<OrderActivityDO> wrapper = new BaseLambdaQueryWrapper<>(OrderActivityDO.class);
        wrapper.in(OrderActivityDO::getOrderId, orderIds);
        return wrapper;
    }
}
