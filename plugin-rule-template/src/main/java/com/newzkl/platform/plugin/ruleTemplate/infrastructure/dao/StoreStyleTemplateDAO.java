package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleTemplateQuery;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleTemplateDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 门店样式模板持久化；归属与样板可见性由业务层显式限制
 */
@Mapper
public interface StoreStyleTemplateDAO extends BaseMapper<StoreStyleTemplateDO> {
    /**
     * 依据模板 ID(集合) 构建查询条件
     *
     * <p>主键定位复用 {@code query.idList} (单元素时等价于主键等值), 不再单独提供按 ID 方法</p>
     *
     * @param query 查询条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<StoreStyleTemplateDO> getLw(StoreStyleTemplateQuery query) {
        String codePrefix = BusinessType.STORE_STYLE_TEMPLATE.getPrefix();
        String code = query.getCode();
        if (StrUtil.isNotBlank(code) && !StrUtil.startWith(code, codePrefix)) {
            query.setCode(codePrefix + code);
        }
        BaseLambdaQueryWrapper<StoreStyleTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(StoreStyleTemplateDO.class);
        wrapper.notEmptyIn(StoreStyleTemplateDO::getId, query.getIdList())
                .notEmptyLikeRight(StoreStyleTemplateDO::getCode, query.getCode())
                .notEmptyLike(StoreStyleTemplateDO::getName, query.getName())
                .notEmptyIn(StoreStyleTemplateDO::getType, query.getTypeList())
                .notNullEq(StoreStyleTemplateDO::getAuditState, query.getAuditState())
                .notEmptyEq(StoreStyleTemplateDO::getStyleCode, query.getStyleCode())
                .notNullNe(StoreStyleTemplateDO::getState, query.getStateNot())
                .notEmptyIn(StoreStyleTemplateDO::getState, query.getStateList())
                .notEmptyIn(StoreStyleTemplateDO::getCreatorId, query.getAccountIdList())
                .notEmptyEq(StoreStyleTemplateDO::getIsModelShop, query.getIsModelShop())
                .between(StoreStyleTemplateDO::getCreateTime, query.getCreateTime())
                .orderByDesc(StoreStyleTemplateDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }

    default BaseLambdaQueryWrapper<StoreStyleTemplateDO> getCodeLw(String code, StoreStyleTemplateQuery query) {
        String codePrefix = BusinessType.STORE_STYLE_TEMPLATE.getPrefix();
        if (StrUtil.isNotBlank(code) && !StrUtil.startWith(code, codePrefix)) {
            code = codePrefix + code;
        }
        BaseLambdaQueryWrapper<StoreStyleTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(StoreStyleTemplateDO.class);
        wrapper.notEmptyEq(StoreStyleTemplateDO::getCode, code);
        if (query != null) {
            wrapper
                    .notEmptyIn(StoreStyleTemplateDO::getType, query.getTypeList())
                    .notNullEq(StoreStyleTemplateDO::getAuditState, query.getAuditState())
                    .notEmptyEq(StoreStyleTemplateDO::getStyleCode, query.getStyleCode())
                    .notNullNe(StoreStyleTemplateDO::getState, query.getStateNot())
                    .notEmptyIn(StoreStyleTemplateDO::getState, query.getStateList())
                    .notEmptyEq(StoreStyleTemplateDO::getIsModelShop, query.getIsModelShop());
        }
        return wrapper;
    }

}


