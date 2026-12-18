package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.platform.WorkbenchStatConfigDTO;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;

import java.util.List;

/**
 * AI 工作台统计卡片演示配置领域服务(平台级)
 *
 * <p>口径与知链首页展示策略同型: 展示值 = 真实聚合值 + 后台配置演示值</p>
 */
public interface WorkbenchStatDomain {

    /**
     * 查全部演示配置 (以枚举为权威补默认行)
     *
     * @return 配置列表, 每个卡片类型固定一条
     */
    List<WorkbenchStatConfigDTO> listWithDefault();

    /**
     * 保存演示配置 (逐项 upsert, 保存即生效)
     *
     * @param configs 配置列表
     */
    void saveConfigs(List<WorkbenchStatConfigDTO> configs);

    /**
     * 真实值叠加演示值
     *
     * @param real 真实聚合值 (可空字段按 0 叠加)
     * @return 叠加后的展示值, 入参 null 返回 null
     */
    AiWorkbenchLandingRes overlay(AiWorkbenchLandingRes real);
}
