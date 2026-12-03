package com.newzkl.platform.plugin.appmarket.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketRewardRuleTemplateDO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 奖励发放规则模板 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface AppMarketRewardRuleTemplateDAO extends BaseMapper<AppMarketRewardRuleTemplateDO> {

    /**
     * 按名称查询模板
     *
     * @param name 模板名称
     * @return 模板, 不存在返回 null
     */
    default AppMarketRewardRuleTemplateDO selectByName(String name) {
        return selectOne(new BaseLambdaQueryWrapper<AppMarketRewardRuleTemplateDO>()
                .eq(AppMarketRewardRuleTemplateDO::getName, name));
    }

    /**
     * 构建模板查询条件
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<AppMarketRewardRuleTemplateDO> getLw(AppMarketRewardRuleTemplateQuery query) {
        BaseLambdaQueryWrapper<AppMarketRewardRuleTemplateDO> lw = new BaseLambdaQueryWrapper<>();
        lw.orderBy(query);
        lw.orderByDesc(AppMarketRewardRuleTemplateDO::getCreateTime);
        return lw;
    }
}
