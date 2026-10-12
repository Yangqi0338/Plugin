package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleTemplateDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店样式模板持久化；归属与样板可见性由业务层显式限制
 */
@Mapper
public interface StoreStyleTemplateDAO extends BaseMapper<StoreStyleTemplateDO> {
    /**
     * 依据模板 ID、名称、首页编码、归属及审核条件构建查询，不注入当前用户
     */
    default BaseLambdaQueryWrapper<StoreStyleTemplateDO> getLw(StoreStyleTemplateQuery query) {
        BaseLambdaQueryWrapper<StoreStyleTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(StoreStyleTemplateDO.class);
        if (query == null) {
            return wrapper;
        }
        if (query.getType() != StoreStyleTemplateEnum.Type.MODEL_SHOP) {
            query.setCreatorId(SecurityUtils.getAccountId());
        }
        wrapper.notEmptyIn(StoreStyleTemplateDO::getId, query.getIdList())
                .notEmptyLike(StoreStyleTemplateDO::getModelShopName, query.getModelShopName())
                .notNullEq(StoreStyleTemplateDO::getType, query.getType())
                .notNullNe(StoreStyleTemplateDO::getType,
                        query.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP
                                ? null : StoreStyleTemplateEnum.Type.MODEL_SHOP)
                .notNullEq(StoreStyleTemplateDO::getAuditState, query.getAuditState())
                .notEmptyEq(StoreStyleTemplateDO::getStyleCode, query.getStyleCode())
                .notNullEq(StoreStyleTemplateDO::getCreatorId, query.getCreatorId())
                .jsonLike(StoreStyleTemplateDO::getExecutor, "createName", query.getCreateName())
                .notNullEq(StoreStyleTemplateDO::getState, query.getState())
                .notNullNe(StoreStyleTemplateDO::getState, query.getStateNot())
                .notEmptyIn(StoreStyleTemplateDO::getState, query.getStateList())
                .between(StoreStyleTemplateDO::getCreateTime, query.getCreateTime())
                .orderByDesc(StoreStyleTemplateDO::getId);
        return wrapper;
    }
}

