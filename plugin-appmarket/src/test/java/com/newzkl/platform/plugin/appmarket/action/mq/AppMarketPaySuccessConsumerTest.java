package com.newzkl.platform.plugin.appmarket.action.mq;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRightsGrantDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 支付成功消费者测试
 *
 * <p>消费编排: 落应用订单, 仅活动类来源行触发权益发放; 异常向上抛出由 MQ 重投,
 * 幂等由应用订单与台账唯一键承担</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("支付成功消费者")
class AppMarketPaySuccessConsumerTest {

    /** 活动应用ID */
    private static final Long APP_ID = 88L;
    /** 模板应用ID */
    private static final Long TEMPLATE_APP_ID = 300L;

    @Mock
    private AppMarketAppOrderDomain appMarketAppOrderDomain;
    @Mock
    private AppMarketRightsGrantDomain appMarketRightsGrantDomain;

    @InjectMocks
    private AppMarketPaySuccessConsumer appMarketPaySuccessConsumer;

    @Test
    @DisplayName("缺少订单ID: 直接跳过")
    void remoteProcess_missingOrderId_skips() {
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();

        appMarketPaySuccessConsumer.remoteProcess(event, Map.of());

        verifyNoInteractions(appMarketAppOrderDomain, appMarketRightsGrantDomain);
    }

    @Test
    @DisplayName("无命中应用: 不触发权益发放")
    void remoteProcess_noMatch_noRights() {
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(List.of());

        appMarketPaySuccessConsumer.remoteProcess(event(), Map.of());

        verifyNoInteractions(appMarketRightsGrantDomain);
    }

    @Test
    @DisplayName("活动与模板同单命中: 仅活动来源行触发权益发放")
    void remoteProcess_activityAndTemplate_issuesOnlyActivity() {
        AppMarketAppOrderDTO activityOrder = appOrder(APP_ID, true);
        AppMarketAppOrderDTO templateOrder = appOrder(TEMPLATE_APP_ID, false);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(List.of(activityOrder, templateOrder));
        when(appMarketRightsGrantDomain.issue(activityOrder)).thenReturn(true);

        appMarketPaySuccessConsumer.remoteProcess(event(), Map.of());

        verify(appMarketRightsGrantDomain).issue(activityOrder);
        verify(appMarketRightsGrantDomain, never()).issue(templateOrder);
    }

    @Test
    @DisplayName("重复投递已发放: 权益跳过不阻断")
    void remoteProcess_alreadyGranted_completes() {
        AppMarketAppOrderDTO activityOrder = appOrder(APP_ID, true);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(List.of(activityOrder));
        when(appMarketRightsGrantDomain.issue(activityOrder)).thenReturn(false);

        assertDoesNotThrow(() -> appMarketPaySuccessConsumer.remoteProcess(event(), Map.of()));

        verify(appMarketRightsGrantDomain).issue(activityOrder);
    }

    @Test
    @DisplayName("发放失败: 异常上抛由 MQ 重投")
    void remoteProcess_issueFailed_propagates() {
        AppMarketAppOrderDTO activityOrder = appOrder(APP_ID, true);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(List.of(activityOrder));
        when(appMarketRightsGrantDomain.issue(activityOrder)).thenThrow(new IllegalStateException("开户失败"));

        assertThrows(IllegalStateException.class,
                () -> appMarketPaySuccessConsumer.remoteProcess(event(), Map.of()));
    }

    private OrderGoodsSoldEvent event() {
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(7001L);
        event.setOrderNo("O202612030000000001");
        return event;
    }

    private AppMarketAppOrderDTO appOrder(Long appId, boolean fromSource) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(7001L);
        appOrder.setAppId(appId);
        appOrder.setAppType(fromSource ? AppMarketEnum.AppType.PARTNER_ORDER
                : AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        if (fromSource) {
            appOrder.setSourceAppId(appId);
            appOrder.setSourceAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        }
        return appOrder;
    }
}
