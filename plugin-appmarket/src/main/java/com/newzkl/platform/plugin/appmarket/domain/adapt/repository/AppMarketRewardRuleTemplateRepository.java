package com.newzkl.platform.plugin.appmarket.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketRewardRuleTemplateQuery;

/**
 * 奖励发放规则模板仓储
 *
 * @author noah
 */
public interface AppMarketRewardRuleTemplateRepository {

    /**
     * 按主键查询模板
     *
     * @param id 模板ID
     * @return 模板, 不存在返回 null
     */
    AppMarketRewardRuleTemplateDTO get(Long id);

    /**
     * 按名称查询模板
     *
     * @param name 模板名称
     * @return 模板, 不存在返回 null
     */
    AppMarketRewardRuleTemplateDTO getByName(String name);

    /**
     * 新增模板
     *
     * @param template 模板
     * @return 新记录主键
     */
    Long save(AppMarketRewardRuleTemplateDTO template);

    /**
     * 更新模板
     *
     * @param template 模板
     * @return 影响行数
     */
    int update(AppMarketRewardRuleTemplateDTO template);

    /**
     * 按主键逻辑删除模板
     *
     * @param id 模板ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 分页查询模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    Page<AppMarketRewardRuleTemplateDTO> page(AppMarketRewardRuleTemplateQuery query);
}
