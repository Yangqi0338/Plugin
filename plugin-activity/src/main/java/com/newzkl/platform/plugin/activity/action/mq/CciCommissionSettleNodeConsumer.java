package com.newzkl.platform.plugin.activity.action.mq;

import com.newzkl.platform.plugin.activity.domain.adapt.api.OrderApi;
import com.newzkl.platform.plugin.activity.domain.service.CciCommissionDomain;
import com.newzkl.platform.plugin.activity.model.event.CciSettleDoneEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

/**
 * CCI 分佣发放消费者 (结算完成节点)
 *
 * <p>消费结算完成事件 {@code ORDER_SETTLE_DONE}: 事件为供应商月度聚合维度, 先按结算单主键
 * 反查归属订单, 再逐单以 SETTLED 节点触发分佣入账 (记录已由支付完成事件预建);
 * 领域侧比对订单快照结算节点后入账, 非 SETTLED 快照的订单静默跳过, 抛出异常交框架重试</p>
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.CCI_COMMISSION_SETTLE_MESSAGE, tag = MQ.Tag.ORDER_SETTLE_DONE)
public class CciCommissionSettleNodeConsumer extends AbstractMessageMQPushConsumer<CciSettleDoneEvent> {

    @Autowired
    private CciCommissionDomain cciCommissionDomain;
    @Autowired
    private OrderApi orderApi;

    @Override
    public void remoteProcess(CciSettleDoneEvent message, Map<String, Object> extMap) {
        if (message == null || message.getSettleRecordId() == null) {
            log.warn("[market][cci-commission] 结算完成事件缺少结算单ID, 跳过分佣发放");
            return;
        }
        List<Long> orderIds = orderApi.orderIdsBySettleRecord(message.getSettleRecordId());
        if (orderIds.isEmpty()) {
            log.info("[market][cci-commission] 结算单无归属订单, settleRecordId={}", message.getSettleRecordId());
            return;
        }
        orderIds.forEach(orderId -> {
            int count = cciCommissionDomain.grantCommissionsForNode(orderId, CciActivityEnum.SettleNode.SETTLED);
            log.info("[market][cci-commission] 结算完成节点分佣处理完成, settleRecordId={}, orderId={}, recordCount={}",
                    message.getSettleRecordId(), orderId, count);
        });
    }
}
