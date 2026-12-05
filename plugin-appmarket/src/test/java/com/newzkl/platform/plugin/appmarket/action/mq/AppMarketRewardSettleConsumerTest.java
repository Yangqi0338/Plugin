package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.model.event.SettleDoneEvent;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.application.service.AppMarketRewardSettlementService;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketOrderApi;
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
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 结算完成节点消费者测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("结算完成节点消费者")
class AppMarketRewardSettleConsumerTest {

    private static final LocalDateTime OCCURRED_AT = LocalDateTime.of(2026, 12, 4, 11, 0);

    @Mock
    private AppMarketRewardSettlementService appMarketRewardSettlementService;
    @Mock
    private AppMarketOrderApi appMarketOrderApi;

    @InjectMocks
    private AppMarketRewardSettleConsumer appMarketRewardSettleConsumer;

    @Test
    @DisplayName("结算完成: 反查订单后逐单结算")
    void remoteProcess_settleDone_settlesEachOrder() {
        when(appMarketOrderApi.orderIdsBySettleRecord(88L)).thenReturn(List.of(7001L, 7002L));

        appMarketRewardSettleConsumer.remoteProcess(event(), Map.of());

        verify(appMarketRewardSettlementService).settleAndIssue(7001L,
                AppMarketEnum.SettlementTime.SETTLED, OCCURRED_AT);
        verify(appMarketRewardSettlementService).settleAndIssue(7002L,
                AppMarketEnum.SettlementTime.SETTLED, OCCURRED_AT);
    }

    @Test
    @DisplayName("结算单无归属订单: 跳过")
    void remoteProcess_noOrders_skips() {
        when(appMarketOrderApi.orderIdsBySettleRecord(88L)).thenReturn(List.of());

        appMarketRewardSettleConsumer.remoteProcess(event(), Map.of());

        verifyNoInteractions(appMarketRewardSettlementService);
    }

    @Test
    @DisplayName("缺少结算单ID: 跳过")
    void remoteProcess_missingSettleRecord_skips() {
        SettleDoneEvent event = new SettleDoneEvent();
        event.setOccurredAt(OCCURRED_AT);

        appMarketRewardSettleConsumer.remoteProcess(event, Map.of());

        verifyNoInteractions(appMarketOrderApi, appMarketRewardSettlementService);
    }

    private SettleDoneEvent event() {
        return new SettleDoneEvent(88L, 100L, Money.of("1000"), Money.of("10"), OCCURRED_AT);
    }
}
