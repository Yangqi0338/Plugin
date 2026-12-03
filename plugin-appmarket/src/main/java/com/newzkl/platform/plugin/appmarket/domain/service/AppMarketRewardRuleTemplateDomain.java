package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;

/**
 * 奖励发放规则模板领域服务
 *
 * @author noah
 */
public interface AppMarketRewardRuleTemplateDomain {

    /**
     * 创建模板
     *
     * @param name 模板名称
     * @param config 规则配置
     * @return 新模板ID
     */
    Long create(String name, AppMarketRewardRuleTemplateConfig config);

    /**
     * 更新模板
     *
     * @param id 模板ID
     * @param name 模板名称
     * @param config 规则配置
     */
    void update(Long id, String name, AppMarketRewardRuleTemplateConfig config);

    /**
     * 逻辑删除模板
     *
     * @param id 模板ID
     */
    void delete(Long id);

    /**
     * 分页查询模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    Page<AppMarketRewardRuleTemplateDTO> page(AppMarketRewardRuleTemplateQuery query);

    /**
     * 查询模板详情
     *
     * @param id 模板ID
     * @return 模板详情
     */
    AppMarketRewardRuleTemplateDTO detail(Long id);
}
