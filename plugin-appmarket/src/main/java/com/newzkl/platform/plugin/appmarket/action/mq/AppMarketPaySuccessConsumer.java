package com.newzkl.platform.plugin.appmarket.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRightsGrantDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

/**
 * 应用市场支付成功消费者
 *
 * <p>统一消费落应用订单 (活动类按来源直查 + 模板类按商品反查), 随后仅活动类来源行触发权益发放;
 * 应用订单与台账唯一键承担重投幂等, 发放失败异常上抛由 MQ 重投补发</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.APPMARKET_RIGHTS_MESSAGE, tag = MQ.Tag.ORDER_PAY_SUCCESS)
public class AppMarketPaySuccessConsumer extends AbstractMessageMQPushConsumer<OrderGoodsSoldEvent> {

    @Autowired
    private AppMarketAppOrderDomain appMarketAppOrderDomain;

    @Autowired
    private AppMarketRightsGrantDomain appMarketRightsGrantDomain;

    /**
     * 支付成功事件处理: 应用订单落库 + 活动类来源应用权益发放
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
        List<AppMarketAppOrderDTO> appOrders = appMarketAppOrderDomain.handlePaySuccess(message);
        if (CollUtil.isEmpty(appOrders)) {
            return;
        }
        int grantedCount = 0;
        for (AppMarketAppOrderDTO appOrder : appOrders) {
            log.info("[appmarket][rights] 应用订单匹配, orderId={}, appId={}, appType={}, sourceAppId={}, accountId={}, goodsAmount={}, persist={}",
                    message.getOrderId(), appOrder.getAppId(), appOrder.getAppType(), appOrder.getSourceAppId(),
                    appOrder.getAccountId(), appOrder.getGoodsAmount(), appOrder.getId() == null ? "EXISTED" : "CREATED");
            if (appOrder.getSourceAppId() == null) {
                continue;
            }
            boolean granted = appMarketRightsGrantDomain.issue(appOrder);
            if (granted) {
                grantedCount++;
            }
            log.info("[appmarket][rights] 权益发放完成, orderId={}, appId={}, accountId={}, granted={}",
                    message.getOrderId(), appOrder.getAppId(), appOrder.getAccountId(), granted);
        }
        log.info("[appmarket][rights] 支付成功处理完成, orderId={}, appOrderCount={}, grantedCount={}",
                message.getOrderId(), appOrders.size(), grantedCount);
    }
}
