package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;

/**
 * 应用市场奖励发放领域服务
 *
 * <p>金豆即时入余额科目, CCI 到期换算后入 CCI币账户; 发放失败不回滚计划,
 * 计划保持待发放由任务重试, 重试复用已落库换算结果</p>
 *
 * @author noah
 */
public interface AppMarketRewardIssueDomain {

    /**
     * 发放订单下已到期的待发放计划
     *
     * <p>逐笔隔离异常, 单笔失败仅记录错误日志, 不影响其他计划</p>
     *
     * @param orderId 订单主键
     * @return 本次发放成功的计划数
     */
    int issueDueByOrder(Long orderId);

    /**
     * 发放单笔计划
     *
     * @param plan 待发放计划
     * @return 本次发放成功返回 true, 已发放或并发已处理返回 false
     */
    boolean issue(AppMarketRewardPlanDTO plan);
}
