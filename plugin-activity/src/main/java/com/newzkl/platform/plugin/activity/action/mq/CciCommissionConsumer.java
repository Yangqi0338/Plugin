package com.newzkl.platform.plugin.activity.action.mq;

import com.newzkl.platform.plugin.activity.domain.service.CciCommissionDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

/**
 * CCI 分佣发放消费者 (支付完成节点)
 *
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.CCI_COMMISSION_MESSAGE, tag = MQ.Tag.GOODS_ORDER_PAY_SUCCESS)
public class CciCommissionConsumer extends AbstractMessageMQPushConsumer<GoodsPaySuccessEvent> {

    @Autowired
    private CciCommissionDomain cciCommissionDomain;

    @Override
    public void remoteProcess(GoodsPaySuccessEvent message, Map<String, Object> extMap) {
        if (message == null || message.getOrderId() == null) {
            log.warn("[market][cci-commission] 支付成功事件缺少订单ID, 跳过分佣发放");
            return;
        }
        int count = cciCommissionDomain.grantCommissions(message.getOrderId());
        log.info("[market][cci-commission] 支付完成分佣处理完成, orderId={}, recordCount={}",
                message.getOrderId(), count);
    }
}
