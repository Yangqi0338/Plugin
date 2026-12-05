package com.newzkl.platform.plugin.appmarket.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.model.event.SettleDoneEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketOrderApi;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 应用市场奖励结算消费者 (结算完成节点)
 *
 * <p>结算完成事件为供应商月度聚合维度, 先按结算单反查归属订单, 再逐单以已结算节点触发结算</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.APPMARKET_REWARD_SETTLE_MESSAGE, tag = MQ.Tag.ORDER_SETTLE_DONE)
public class AppMarketRewardSettleConsumer extends AbstractMessageMQPushConsumer<SettleDoneEvent> {

    @Autowired
    private AppMarketRewardSettlementService appMarketRewardSettlementService;

    @Autowired
    private AppMarketOrderApi appMarketOrderApi;

    /**
     * 处理结算完成事件: 反查订单后逐单结算并发放到期笔次
     *
     * @param message 结算完成事件
     * @param extMap 消息附加属性
     */
    @Override
    public void remoteProcess(SettleDoneEvent message, Map<String, Object> extMap) {
        if (message == null || message.getSettleRecordId() == null) {
            log.warn("[appmarket][reward] 结算完成事件缺少结算单ID, 跳过奖励结算");
            return;
        }
        List<Long> orderIds = appMarketOrderApi.orderIdsBySettleRecord(message.getSettleRecordId());
        if (CollUtil.isEmpty(orderIds)) {
            log.info("[appmarket][reward] 结算单无归属订单, settleRecordId={}", message.getSettleRecordId());
            return;
        }
        LocalDateTime nodeTime = message.getOccurredAt() == null ? LocalDateTime.now() : message.getOccurredAt();
        for (Long orderId : orderIds) {
            appMarketRewardSettlementService.settleAndIssue(orderId, AppMarketEnum.SettlementTime.SETTLED, nodeTime);
        }
        log.info("[appmarket][reward] 结算完成节点处理完成, settleRecordId={}, orderCount={}",
                message.getSettleRecordId(), orderIds.size());
    }
}
