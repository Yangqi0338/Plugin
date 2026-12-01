package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityOrderRelationDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * CCI 活动订单关联 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityOrderRelationDAO extends BaseMapper<CciActivityOrderRelationDO> {

    /**
     * 构建单订单关联查询条件
     *
     * @param orderId 订单ID
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityOrderRelationDO> getLw(Long orderId) {
        BaseLambdaQueryWrapper<CciActivityOrderRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityOrderRelationDO.class);
        wrapper.eq(CciActivityOrderRelationDO::getOrderId, orderId);
        return wrapper;
    }

    /**
     * 构建订单集关联查询条件
     *
     * @param orderIds 订单ID集合
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityOrderRelationDO> getLwIn(List<Long> orderIds) {
        BaseLambdaQueryWrapper<CciActivityOrderRelationDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityOrderRelationDO.class);
        wrapper.in(CciActivityOrderRelationDO::getOrderId, orderIds);
        return wrapper;
    }
}
