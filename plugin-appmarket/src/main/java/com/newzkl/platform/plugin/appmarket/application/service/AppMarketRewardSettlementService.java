package com.newzkl.platform.plugin.appmarket.application.service;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;

import java.time.LocalDateTime;

/**
 * 应用市场奖励结算应用编排服务
 *
 * <p>收敛支付成功与各结算节点的用例编排: 应用订单落库 → 活动来源权益发放 → 按节点结算 → 补发到期笔次;
 * 不套本地事务, 结算事务在领域层, 发放依赖换算记录号与钱包单号幂等; 处于活动事务时发放登记到提交后执行,
 * 失败笔次留待兜底任务, 不回滚已提交的计划与消息消费</p>
 *
 * @author noah
 */
public interface AppMarketRewardSettlementService {

    /**
     * 支付成功处理: 落应用订单, 活动来源行发放权益, 并按支付完成节点结算与补发
     *
     * <p>重投时匹配可能因应用状态变化返回 null, 结算仍按库内待结算应用订单执行</p>
     *
     * @param event 订单商品售出事件
     * @return 命中的应用订单, 无命中返回 null
     */
    AppMarketAppOrderDTO handlePaySuccess(OrderGoodsSoldEvent event);

    /**
     * 按结算节点结算并发放到期笔次
     *
     * <p>处于活动事务时登记提交后发放, 回滚不发放; 无事务上下文时同步发放</p>
     *
     * @param orderId 订单主键
     * @param node 到达的结算节点
     * @param nodeTime 节点事件发生时间, 可空取当前时间
     * @return 同步发放成功的计划数, 事务内登记提交后发放返回 0
     */
    int settleAndIssue(Long orderId, AppMarketEnum.SettlementTime node, LocalDateTime nodeTime);
}
