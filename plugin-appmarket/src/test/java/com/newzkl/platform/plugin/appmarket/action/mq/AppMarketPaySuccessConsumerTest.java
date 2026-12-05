package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 支付成功消费者测试
 *
 * <p>消费者只做消息校验与用例调用, 编排逻辑由应用服务测试覆盖</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("支付成功消费者")
class AppMarketPaySuccessConsumerTest {

    @Mock
    private AppMarketRewardSettlementService appMarketRewardSettlementService;

    @InjectMocks
    private AppMarketPaySuccessConsumer appMarketPaySuccessConsumer;

    @Test
    @DisplayName("缺少订单ID: 直接跳过")
    void remoteProcess_missingOrderId_skips() {
        appMarketPaySuccessConsumer.remoteProcess(new OrderGoodsSoldEvent(), Map.of());

        verifyNoInteractions(appMarketRewardSettlementService);
    }

    @Test
    @DisplayName("正常事件: 委托应用编排服务处理")
    void remoteProcess_validEvent_delegates() {
        OrderGoodsSoldEvent event = event();

        appMarketPaySuccessConsumer.remoteProcess(event, Map.of());

        verify(appMarketRewardSettlementService).handlePaySuccess(event);
    }

    @Test
    @DisplayName("编排失败: 异常上抛由 MQ 重投")
    void remoteProcess_failed_propagates() {
        when(appMarketRewardSettlementService.handlePaySuccess(any())).thenThrow(new IllegalStateException("失败"));

        assertThrows(IllegalStateException.class,
                () -> appMarketPaySuccessConsumer.remoteProcess(event(), Map.of()));
    }

    private OrderGoodsSoldEvent event() {
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(7001L);
        event.setOrderNo("O202612030000000001");
        return event;
    }
}
