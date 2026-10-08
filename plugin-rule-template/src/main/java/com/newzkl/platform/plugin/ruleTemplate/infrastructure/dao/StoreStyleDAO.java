package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店样式表Mapper接口
 */
@Mapper
public interface StoreStyleDAO extends BaseMapper<StoreStyleDO> {

    /**
     * 构建门店样式查询条件
     *
     * @param query 查询入参, 可为 null
     * @return 查询包装器, 恒非 null
     */
    default BaseLambdaQueryWrapper<StoreStyleDO> getLw(StoreStyleQuery query) {
        query.setCreatorId(SecurityUtils.getAccountId());
        query.setClient(SecurityUtils.getClient());

        return new BaseLambdaQueryWrapper<>(StoreStyleDO.class)
                .notEmptyEq(StoreStyleDO::getState, query.getState())
                .notNullNe(StoreStyleDO::getState, query.getStateNot())
                .notEmptyEq(StoreStyleDO::getCreatorId, query.getCreatorId())
                .notEmptyEq(StoreStyleDO::getClient, query.getClient())
                .notEmptyEq(StoreStyleDO::getModelShopId, query.getModelShopId())
                .notEmptyEq(StoreStyleDO::getIsModelShop, query.getIsModelShop())
                .notEmptyEq(StoreStyleDO::getStyleCode, query.getStyleCodeList())
                .likeList(query.getSearchContent(), StoreStyleDO::getStyleCode, StoreStyleDO::getStyleName);
    }
}
