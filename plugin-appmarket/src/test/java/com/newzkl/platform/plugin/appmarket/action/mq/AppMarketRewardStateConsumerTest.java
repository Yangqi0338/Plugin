package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateRecordRPC;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 订单状态节点消费者测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("订单状态节点消费者")
class AppMarketRewardStateConsumerTest {

    private static final LocalDateTime OPERATE_TIME = LocalDateTime.of(2026, 12, 4, 9, 30);

    @Mock
    private AppMarketRewardSettlementService appMarketRewardSettlementService;

    @InjectMocks
    private AppMarketRewardStateConsumer appMarketRewardStateConsumer;

    @Test
    @DisplayName("已收货节点: 按已收货结算")
    void remoteProcess_receivedNode_settles() {
        appMarketRewardStateConsumer.remoteProcess(state(OrderEnum.State.DOWN_RECEIVE), Map.of());

        verify(appMarketRewardSettlementService).settleAndIssue(7001L, AppMarketEnum.SettlementTime.RECEIVED, OPERATE_TIME);
    }

    @Test
    @DisplayName("交易完成节点: 按交易完成结算")
    void remoteProcess_successNode_settles() {
        appMarketRewardStateConsumer.remoteProcess(state(OrderEnum.State.SUCCESS), Map.of());

        verify(appMarketRewardSettlementService).settleAndIssue(7001L,
                AppMarketEnum.SettlementTime.TRADE_COMPLETED, OPERATE_TIME);
    }

    @Test
    @DisplayName("其余状态: 忽略")
    void remoteProcess_otherState_ignored() {
        appMarketRewardStateConsumer.remoteProcess(state(OrderEnum.State.WAIT_DELIVER), Map.of());

        verifyNoInteractions(appMarketRewardSettlementService);
    }

    @Test
    @DisplayName("缺少订单ID或状态: 跳过")
    void remoteProcess_missingFields_skips() {
        OrderStateRecordRPC missingOrder = state(OrderEnum.State.DOWN_RECEIVE);
        missingOrder.setOrderId(null);
        appMarketRewardStateConsumer.remoteProcess(missingOrder, Map.of());
        appMarketRewardStateConsumer.remoteProcess(new OrderStateRecordRPC(), Map.of());

        verifyNoInteractions(appMarketRewardSettlementService);
    }

    @Test
    @DisplayName("操作时间缺失: 以当前时间兜底")
    void remoteProcess_missingOperateTime_usesNow() {
        OrderStateRecordRPC message = state(OrderEnum.State.DOWN_RECEIVE);
        message.setOperateTime(null);

        appMarketRewardStateConsumer.remoteProcess(message, Map.of());

        verify(appMarketRewardSettlementService).settleAndIssue(eq(7001L),
                eq(AppMarketEnum.SettlementTime.RECEIVED), any(LocalDateTime.class));
    }

    private OrderStateRecordRPC state(OrderEnum.State afterState) {
        OrderStateRecordRPC message = new OrderStateRecordRPC();
        message.setOrderId(7001L);
        message.setOrderNo("O202612040000000001");
        message.setAfterOrderState(afterState);
        message.setOperateTime(OPERATE_TIME);
        return message;
    }
}
