package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketActivityDO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketActivityQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用活动 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketActivityDAO extends BaseMapper<AppMarketActivityDO> {

    /**
     * 构建活动查询条件
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<AppMarketActivityDO> getLw(AppMarketActivityQuery query) {
        BaseLambdaQueryWrapper<AppMarketActivityDO> lw = new BaseLambdaQueryWrapper<AppMarketActivityDO>()
                .notEmptyEq(AppMarketActivityDO::getAppType, query.getAppType())
                .notEmptyLike(AppMarketActivityDO::getName, query.getName())
                .notEmptyEq(AppMarketActivityDO::getStatus, query.getStatus());
        lw.orderBy(query);
        return lw;
    }
}
