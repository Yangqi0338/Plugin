package com.newzkl.platform.plugin.appmarket.domain.service;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 应用市场奖励结算领域服务
 *
 * <p>应用订单到达快照结算节点时, 按应用配置与规则快照生成发放计划并推进结算状态;
 * 结算阶段不重新匹配应用、不校验应用启用与生效</p>
 *
 * @author noah
 */
public interface AppMarketRewardDomain {

    /**
     * 按结算节点结算订单下的应用订单
     *
     * @param orderId 订单主键
     * @param node 到达的结算节点
     * @param nodeTime 节点事件发生时间, 可空取当前时间
     * @return 本次生成的发放计划, 节点不一致/已结算/无配置返回空列表
     */
    List<AppMarketRewardPlanDTO> settleByNode(Long orderId, AppMarketEnum.SettlementTime node, LocalDateTime nodeTime);
}
