package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.base.biz.order.model.event.RefundStateEvent;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code RefundStateNotifyConsumer#accept} 过滤测试
 *
 * <p>纯 JUnit 5。锁定: 保留 OrderType.CHANNEL 闸门; 只放行
 * SUCCESS / RECEIVE_WAIT / REFUSE (按 code 比较); 其余状态与 null 拦截。</p>
 *
 * @author KC
 */
@DisplayName("售后状态通知过滤")
class RefundStateNotifyConsumerTest {

    private final RefundStateNotifyConsumer consumer = new RefundStateNotifyConsumer();

    /**
     * 已完成: 放行
     */
    @Test
    @DisplayName("newState=SUCCESS 放行")
    void successAccepted() {
        assertTrue(consumer.accept(event(RefundEnum.State.SUCCESS)));
    }

    /**
     * 待确认收货: 放行
     */
    @Test
    @DisplayName("newState=RECEIVE_WAIT 放行")
    void receiveWaitAccepted() {
        assertTrue(consumer.accept(event(RefundEnum.State.RECEIVE_WAIT)));
    }

    /**
     * 已拒绝: 放行
     */
    @Test
    @DisplayName("newState=REFUSE 放行")
    void refuseAccepted() {
        assertTrue(consumer.accept(event(RefundEnum.State.REFUSE)));
    }

    /**
     * 待渠道商审核: 拦截
     */
    @Test
    @DisplayName("newState=CHANNEL_WAIT 拦截")
    void channelWaitRejected() {
        assertFalse(consumer.accept(event(RefundEnum.State.CHANNEL_WAIT)));
    }

    /**
     * 退款中: 拦截
     */
    @Test
    @DisplayName("newState=MONEY_ING 拦截")
    void moneyIngRejected() {
        assertFalse(consumer.accept(event(RefundEnum.State.MONEY_ING)));
    }

    /**
     * newState 为 null: 拦截
     */
    @Test
    @DisplayName("newState=null 拦截")
    void nullStateRejected() {
        assertFalse(consumer.accept(event(null)));
    }

    /**
     * 非渠道商订单: 沿用原闸门拦截
     */
    @Test
    @DisplayName("orderType=MEMBER 拦截")
    void memberOrderRejected() {
        RefundStateEvent event = event(RefundEnum.State.SUCCESS);
        event.setOrderType(OrderEnum.OrderType.MEMBER);
        assertFalse(consumer.accept(event));
    }

    /**
     * 构造渠道商售后状态事件
     *
     * @param newState 变更后状态
     * @return 事件
     */
    private static RefundStateEvent event(RefundEnum.State newState) {
        RefundStateEvent event = new RefundStateEvent();
        event.setOrderType(OrderEnum.OrderType.CHANNEL);
        event.setChannelId(1L);
        event.setRefundId(1L);
        event.setNewState(newState);
        return event;
    }
}
