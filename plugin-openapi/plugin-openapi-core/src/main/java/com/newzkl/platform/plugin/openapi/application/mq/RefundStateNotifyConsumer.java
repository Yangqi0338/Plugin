package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.base.biz.order.model.event.RefundStateEvent;
import com.newzkl.platform.base.biz.order.model.support.api.openapi.ApiRefundStateEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 售后单状态变更开发者回调
 *
 * <p>只关心渠道商订单 收件人即下单主体本身</p>
 *
 * @author KC
 */
@MQConsumer(consumerGroup = MQ.Tag.OPENAPI_REFUND_STATE_MESSAGE, tag = {MQ.Tag.REFUND_STATE_EVENT})
public class RefundStateNotifyConsumer extends AbstractDeveloperNotifyConsumer<RefundStateEvent> {

    @Override
    protected boolean accept(RefundStateEvent message) {
        if (OrderEnum.OrderType.CHANNEL != message.getOrderType()) {
            return false;
        }
        RefundEnum.State newState = message.getNewState();
        if (newState == null) {
            return false;
        }
        Integer code = newState.getCode();
        return RefundEnum.State.SUCCESS.getCode().equals(code)
                || RefundEnum.State.RECEIVE_WAIT.getCode().equals(code)
                || RefundEnum.State.REFUSE.getCode().equals(code);
    }

    @Override
    protected List<Long> accountIdList(RefundStateEvent message) {
        return message.getChannelId() == null ? Collections.emptyList() : Collections.singletonList(message.getChannelId());
    }

    @Override
    protected Object body(RefundStateEvent message, Map<String, Object> extMap) {
        return new ApiRefundStateEvent(message.getRefundId(), message.getSourceState(), message.getNewState());
    }
}
