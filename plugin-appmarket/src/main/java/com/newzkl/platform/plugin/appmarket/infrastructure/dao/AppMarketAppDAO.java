package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppDO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketAppQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 应用市场应用 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketAppDAO extends BaseMapper<AppMarketAppDO> {

    /**
     * 构建应用查询条件
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<AppMarketAppDO> getLw(AppMarketAppQuery query) {
        BaseLambdaQueryWrapper<AppMarketAppDO> lw = new BaseLambdaQueryWrapper<AppMarketAppDO>()
                .notEmptyEq(AppMarketAppDO::getAppType, query.getAppType())
                .notEmptyLike(AppMarketAppDO::getName, query.getName())
                .notEmptyEq(AppMarketAppDO::getStatus, query.getStatus());
        lw.orderBy(query);
        return lw;
    }
}
