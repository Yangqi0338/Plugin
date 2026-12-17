package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityGoodsDO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityGoodsQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 分销活动商品 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityGoodsDAO extends BaseMapper<CciActivityGoodsDO> {

    /**
     * 构建活动商品查询条件
     *
     * @param req 活动商品查询
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityGoodsDO> getLw(CciActivityGoodsQuery req) {
        BaseLambdaQueryWrapper<CciActivityGoodsDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityGoodsDO.class);
        wrapper.eq(req.getActivityId() != null, CciActivityGoodsDO::getActivityId, req.getActivityId());
        wrapper.eq(req.getChannelId() != null, CciActivityGoodsDO::getChannelId, req.getChannelId());
        wrapper.eq(req.getSpuId() != null, CciActivityGoodsDO::getSpuId, req.getSpuId());
        wrapper.eq(req.getState() != null, CciActivityGoodsDO::getState, req.getState());
        wrapper.orderByAsc(CciActivityGoodsDO::getId);
        wrapper.orderBy(req);
        return wrapper;
    }
}
