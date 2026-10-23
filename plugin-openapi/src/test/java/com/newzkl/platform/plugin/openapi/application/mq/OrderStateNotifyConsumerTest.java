package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.base.biz.order.model.event.OrderStateEvent;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code OrderStateNotifyConsumer#accept} 过滤测试
 *
 * <p>纯 JUnit 5。锁定: 保留 OrderType.CHANNEL 闸门; newState 为
 * MEMBER_WAIT_PAY / CHANNEL_WAIT_PAY 时不推; 其余状态 (含 null) 放行。</p>
 *
 * @author KC
 */
@DisplayName("订单状态通知过滤")
class OrderStateNotifyConsumerTest {

    private final OrderStateNotifyConsumer consumer = new OrderStateNotifyConsumer();

    /**
     * 渠道商待付款: 拦截
     */
    @Test
    @DisplayName("newState=CHANNEL_WAIT_PAY 不推")
    void channelWaitPayRejected() {
        OrderStateEvent event = event(OrderEnum.State.CHANNEL_WAIT_PAY);
        assertFalse(consumer.accept(event));
    }

    /**
     * C端待付款: 拦截
     */
    @Test
    @DisplayName("newState=MEMBER_WAIT_PAY 不推")
    void memberWaitPayRejected() {
        OrderStateEvent event = event(OrderEnum.State.MEMBER_WAIT_PAY);
        assertFalse(consumer.accept(event));
    }

    /**
     * 待发货: 放行
     */
    @Test
    @DisplayName("newState=WAIT_DELIVERY 推")
    void waitDeliveryAccepted() {
        OrderStateEvent event = event(OrderEnum.State.WAIT_DELIVER);
        assertTrue(consumer.accept(event));
    }

    /**
     * newState 为 null: 不剔 放行
     */
    @Test
    @DisplayName("newState=null 放行")
    void nullStateAccepted() {
        OrderStateEvent event = event(null);
        assertTrue(consumer.accept(event));
    }

    /**
     * 非渠道商订单: 沿用原闸门拦截
     */
    @Test
    @DisplayName("orderType=MEMBER 不推")
    void memberOrderRejected() {
        OrderStateEvent event = event(OrderEnum.State.WAIT_DELIVER);
        event.setOrderType(OrderEnum.OrderType.MEMBER);
        assertFalse(consumer.accept(event));
    }

    /**
     * 构造渠道商订单状态事件
     *
     * @param newState 变更后状态
     * @return 事件
     */
    private static OrderStateEvent event(OrderEnum.State newState) {
        OrderStateEvent event = new OrderStateEvent();
        event.setOrderType(OrderEnum.OrderType.CHANNEL);
        event.setChannelId(1L);
        event.setNewState(newState);
        return event;
    }
}
