package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.ModelShopQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.ModelShopDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * ModelShopDAO继承基类
 */
@Mapper
@Repository
public interface ModelShopDAO extends BaseMapper<ModelShopDO> {

    /**
     * 构建ModelShopDO的Lambda查询条件
     * 支持所有字段的动态查询
     *
     * @param query 样板店查询对象
     * @return BaseLambdaQueryWrapper查询包装器
     */
    default BaseLambdaQueryWrapper<ModelShopDO> getLw(ModelShopQuery query) {
        BaseLambdaQueryWrapper<ModelShopDO> wrapper = new BaseLambdaQueryWrapper<>();

        wrapper.notEmptyIn(ModelShopDO::getId, query.getIdList())
                .notEmptyLike(ModelShopDO::getModelShopName, query.getModelShopName())
                .notNullEq(ModelShopDO::getAuditState, query.getAuditState())
                .notEmptyEq(ModelShopDO::getStyleCode, query.getStyleCode())
                .notNullEq(ModelShopDO::getCreatorId, query.getCreatorId())
                .jsonLike(ModelShopDO::getExecutor, "createName", query.getCreateName())
                .notNullEq(ModelShopDO::getState, query.getState())
                .between(ModelShopDO::getCreateTime, query.getCreateTime())
                .orderByDesc(ModelShopDO::getId);
        return wrapper;
    }
}