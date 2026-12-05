package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateRecordRPC;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 应用市场奖励结算消费者 (收货/交易完成节点)
 *
 * <p>只做消息校验与节点映射: 仅已收货与交易完成两个节点触发结算, 其余状态忽略</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.APPMARKET_REWARD_STATE_MESSAGE, tag = MQ.Tag.ORDER_STATE_RECORD_EVENT)
public class AppMarketRewardStateConsumer extends AbstractMessageMQPushConsumer<OrderStateRecordRPC> {

    /**
     * 订单状态 → 结算节点映射
     */
    private static final Map<OrderEnum.State, AppMarketEnum.SettlementTime> STATE_NODES = Map.of(
            OrderEnum.State.DOWN_RECEIVE, AppMarketEnum.SettlementTime.RECEIVED,
            OrderEnum.State.SUCCESS, AppMarketEnum.SettlementTime.TRADE_COMPLETED);

    @Autowired
    private AppMarketRewardSettlementService appMarketRewardSettlementService;

    /**
     * 处理订单状态事件: 到达已收货/交易完成节点时结算并发放到期笔次
     *
     * @param message 订单状态记录
     * @param extMap 消息附加属性
     */
    @Override
    public void remoteProcess(OrderStateRecordRPC message, Map<String, Object> extMap) {
        if (message == null || message.getOrderId() == null || message.getAfterOrderState() == null) {
            log.warn("[appmarket][reward] 订单状态事件缺少订单ID或变更后状态, 跳过奖励结算");
            return;
        }
        AppMarketEnum.SettlementTime node = STATE_NODES.get(message.getAfterOrderState());
        if (node == null) {
            return;
        }
        LocalDateTime nodeTime = message.getOperateTime() == null ? LocalDateTime.now() : message.getOperateTime();
        appMarketRewardSettlementService.settleAndIssue(message.getOrderId(), node, nodeTime);
    }
}
