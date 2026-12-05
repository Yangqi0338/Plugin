package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * 应用市场支付成功消费者
 *
 * <p>只做消息校验与用例调用: 应用订单落库、活动来源权益发放与支付完成节点结算
 * 统一由应用编排服务承担; 幂等由应用订单、台账与计划唯一键承担</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.APPMARKET_RIGHTS_MESSAGE, tag = MQ.Tag.ORDER_PAY_SUCCESS)
public class AppMarketPaySuccessConsumer extends AbstractMessageMQPushConsumer<OrderGoodsSoldEvent> {

    @Autowired
    private AppMarketRewardSettlementService appMarketRewardSettlementService;

    /**
     * 支付成功事件处理
     *
     * @param message 订单商品售出事件
     * @param extMap 消息附加属性
     */
    @Override
    public void remoteProcess(OrderGoodsSoldEvent message, Map<String, Object> extMap) {
        if (message == null || message.getOrderId() == null) {
            log.error("[appmarket][rights] 支付成功事件缺少订单ID, 跳过");
            return;
        }
        appMarketRewardSettlementService.handlePaySuccess(message);
    }
}
