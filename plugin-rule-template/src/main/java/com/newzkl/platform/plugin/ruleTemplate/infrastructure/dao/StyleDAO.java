package com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StyleDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 样式持久化；以模板关联查询样式，不隐式注入当前用户
 */
@Mapper
public interface StyleDAO extends BaseMapper<StyleDO> {
    /**
     * 依据样式 ID、模板、页面类型、状态及编码构建显式查询条件
     *
     * <p>编码条件走 {@code codeList} (单元素时等价于等值), 更新定位复用同一方法:
     * 仅设置 {@code id} 与 {@code codeList} 即可还原原 {@code getLwByCodeAndId} 语义</p>
     */
    default BaseLambdaQueryWrapper<StyleDO> getLw(StyleQuery query) {
        BaseLambdaQueryWrapper<StyleDO> wrapper = new BaseLambdaQueryWrapper<>(StyleDO.class);
        wrapper.orderBy(query);
        return wrapper.notNullEq(StyleDO::getId, query.getId())
                .notNullEq(StyleDO::getTemplateCode, query.getTemplateCode())
                .notNullEq(StyleDO::getPageType, query.getPageType())
                .notNullEq(StyleDO::getState, query.getState())
                .notNullNe(StyleDO::getState, query.getStateNot())
                .notEmptyIn(StyleDO::getCode, query.getCodeList())
                .likeList(query.getSearchContent(), StyleDO::getCode, StyleDO::getName);
    }
}

