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
 * <p>消费 {@code GOODS_ORDER_PAY_SUCCESS}: 支付完成即无条件预建待入账 (WAIT_ENTRY) 分佣记录,
 * 不比对快照结算节点; 快照为 PAY_FINISH (含存量空值兜底) 的订单当场续接入账, 其余节点配置
 * (已收货/交易完成/已结算) 的订单留待对应节点事件消费者入账
 * (普通单/活动缺失/无奖励静默跳过, 入账失败记录留待下次消费补偿); 抛出异常交框架重试</p>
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
