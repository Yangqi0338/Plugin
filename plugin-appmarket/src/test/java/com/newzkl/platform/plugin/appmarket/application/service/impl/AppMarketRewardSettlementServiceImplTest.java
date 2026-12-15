package com.newzkl.platform.plugin.appmarket.application.service.impl;

import com.newzkl.platform.base.biz.order.model.event.OrderGoodsSoldEvent;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketAppOrderDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketPerformanceDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRewardIssueDomain;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketRightsGrantDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 奖励结算应用编排服务测试
 *
 * <p>覆盖支付成功编排顺序（落订单 → 活动来源发权益 → 结算补发）、模板来源不发权益、
 * 无命中仍结算、权益失败中止、节点时间兜底与单节点结算委派</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("奖励结算应用编排服务")
class AppMarketRewardSettlementServiceImplTest {

    private static final Long ORDER_ID = 7001L;
    private static final LocalDateTime PAY_TIME = LocalDateTime.of(2026, 12, 4, 10, 0);

    @Mock
    private AppMarketAppOrderDomain appMarketAppOrderDomain;
    @Mock
    private AppMarketPerformanceDomain appMarketPerformanceDomain;
    @Mock
    private AppMarketRightsGrantDomain appMarketRightsGrantDomain;
    @Mock
    private AppMarketRewardDomain appMarketRewardDomain;
    @Mock
    private AppMarketRewardIssueDomain appMarketRewardIssueDomain;
    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private AppMarketRewardSettlementServiceImpl appMarketRewardSettlementService;

    @Test
    @DisplayName("活动来源订单: 发权益后按支付完成节点结算")
    void handlePaySuccess_activityOrder_issuesRightsAndSettles() {
        AppMarketAppOrderDTO appOrder = appOrder(true);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(appOrder);
        when(appMarketRightsGrantDomain.issue(appOrder)).thenReturn(true);
        when(appMarketRewardDomain.settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, PAY_TIME))
                .thenReturn(List.of(new AppMarketRewardPlanDTO()));
        when(appMarketRewardIssueDomain.issueDueByOrder(ORDER_ID)).thenReturn(2);

        AppMarketAppOrderDTO result = appMarketRewardSettlementService.handlePaySuccess(event(PAY_TIME));

        assertEquals(appOrder, result);
        verify(appMarketRightsGrantDomain).issue(appOrder);
        verify(appMarketRewardDomain).settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, PAY_TIME);
        verify(appMarketRewardIssueDomain).issueDueByOrder(ORDER_ID);
    }

    @Test
    @DisplayName("模板订单: 不发权益, 照常结算")
    void handlePaySuccess_templateOrder_noRights() {
        AppMarketAppOrderDTO appOrder = appOrder(false);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(appOrder);

        appMarketRewardSettlementService.handlePaySuccess(event(PAY_TIME));

        verify(appMarketRightsGrantDomain, never()).issue(any());
        verify(appMarketRewardDomain).settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, PAY_TIME);
    }

    @Test
    @DisplayName("未命中应用: 返回 null, 仍按库内待结算应用订单结算")
    void handlePaySuccess_noMatch_stillSettles() {
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(null);

        AppMarketAppOrderDTO result = appMarketRewardSettlementService.handlePaySuccess(event(PAY_TIME));

        assertNull(result);
        verify(appMarketRightsGrantDomain, never()).issue(any());
        verify(appMarketRewardDomain).settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.PAYMENT_COMPLETED, PAY_TIME);
    }

    @Test
    @DisplayName("权益发放失败: 异常上抛, 不再进入结算")
    void handlePaySuccess_rightsFailure_propagates() {
        AppMarketAppOrderDTO appOrder = appOrder(true);
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(appOrder);
        when(appMarketRightsGrantDomain.issue(appOrder)).thenThrow(new IllegalStateException("开户失败"));

        assertThrows(IllegalStateException.class,
                () -> appMarketRewardSettlementService.handlePaySuccess(event(PAY_TIME)));

        verify(appMarketRewardDomain, never()).settleByNode(any(), any(), any());
    }

    @Test
    @DisplayName("支付时间缺失: 以事件发生时间兜底")
    void handlePaySuccess_payTimeMissing_usesOccurredAt() {
        when(appMarketAppOrderDomain.handlePaySuccess(any())).thenReturn(null);

        appMarketRewardSettlementService.handlePaySuccess(event(null));

        verify(appMarketRewardDomain).settleByNode(eq(ORDER_ID),
                eq(AppMarketEnum.SettlementTime.PAYMENT_COMPLETED), isNull());
    }

    @Test
    @DisplayName("单节点结算: 返回发放成功笔次")
    void settleAndIssue_settlesAndIssues() {
        when(appMarketRewardDomain.settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME))
                .thenReturn(List.of(new AppMarketRewardPlanDTO(), new AppMarketRewardPlanDTO()));
        when(appMarketRewardIssueDomain.issueDueByOrder(ORDER_ID)).thenReturn(1);

        int issued = appMarketRewardSettlementService.settleAndIssue(
                ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME);

        assertEquals(1, issued);
        verify(appMarketRewardDomain).settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME);
        verify(appMarketRewardIssueDomain).issueDueByOrder(ORDER_ID);
    }

    @Test
    @DisplayName("无命中计划: 发放笔次为零")
    void settleAndIssue_noPlans_zeroIssued() {
        when(appMarketRewardDomain.settleByNode(any(), any(), any())).thenReturn(List.of());

        int issued = appMarketRewardSettlementService.settleAndIssue(
                ORDER_ID, AppMarketEnum.SettlementTime.SETTLED, PAY_TIME);

        assertTrue(issued == 0);
    }

    @Test
    @DisplayName("事务内结算: 登记提交后发放, 不立即发放并返回零")
    void settleAndIssue_inTransaction_defersIssueAfterCommit() {
        mockActiveSynchronization();
        try {
            when(appMarketRewardDomain.settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME))
                    .thenReturn(List.of(new AppMarketRewardPlanDTO(), new AppMarketRewardPlanDTO()));
            when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                    .thenReturn(new SimpleTransactionStatus());
            when(appMarketRewardIssueDomain.issueDueByOrder(ORDER_ID)).thenReturn(2);

            int issued = appMarketRewardSettlementService.settleAndIssue(
                    ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME);

            assertEquals(0, issued);
            verify(appMarketRewardIssueDomain, never()).issueDueByOrder(ORDER_ID);

            List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, synchronizations.size());
            synchronizations.forEach(TransactionSynchronization::afterCommit);

            verify(appMarketRewardIssueDomain).issueDueByOrder(ORDER_ID);
            ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
            verify(transactionManager).getTransaction(definition.capture());
            assertEquals(TransactionDefinition.PROPAGATION_NOT_SUPPORTED,
                    definition.getValue().getPropagationBehavior());
        } finally {
            clearSynchronization();
        }
    }

    @Test
    @DisplayName("事务回滚: 不执行提交后发放")
    void settleAndIssue_rollback_doesNotIssue() {
        mockActiveSynchronization();
        try {
            when(appMarketRewardDomain.settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME))
                    .thenReturn(List.of(new AppMarketRewardPlanDTO()));

            appMarketRewardSettlementService.settleAndIssue(
                    ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME);
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(synchronization -> synchronization.afterCompletion(
                            TransactionSynchronization.STATUS_ROLLED_BACK));

            verify(appMarketRewardIssueDomain, never()).issueDueByOrder(ORDER_ID);
        } finally {
            clearSynchronization();
        }
    }

    @Test
    @DisplayName("提交后发放异常: 捕获不外抛, 不阻断消费结果")
    void settleAndIssue_afterCommitIssueFailure_swallowed() {
        mockActiveSynchronization();
        try {
            when(appMarketRewardDomain.settleByNode(ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME))
                    .thenReturn(List.of(new AppMarketRewardPlanDTO()));
            when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                    .thenReturn(new SimpleTransactionStatus());
            when(appMarketRewardIssueDomain.issueDueByOrder(ORDER_ID))
                    .thenThrow(new IllegalStateException("钱包入账异常"));

            appMarketRewardSettlementService.settleAndIssue(
                    ORDER_ID, AppMarketEnum.SettlementTime.RECEIVED, PAY_TIME);
            List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();

            assertDoesNotThrow(() -> synchronizations.forEach(TransactionSynchronization::afterCommit));
            verify(appMarketRewardIssueDomain).issueDueByOrder(ORDER_ID);
        } finally {
            clearSynchronization();
        }
    }

    private void mockActiveSynchronization() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
    }

    private void clearSynchronization() {
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    private AppMarketAppOrderDTO appOrder(boolean fromSource) {
        AppMarketAppOrderDTO appOrder = new AppMarketAppOrderDTO();
        appOrder.setOrderId(ORDER_ID);
        appOrder.setAppId(88L);
        appOrder.setAppType(fromSource ? AppMarketEnum.AppType.PARTNER_ORDER
                : AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        if (fromSource) {
            appOrder.setSourceAppId(88L);
            appOrder.setSourceAppType(AppMarketEnum.AppType.PARTNER_ORDER);
        }
        return appOrder;
    }

    private OrderGoodsSoldEvent event(LocalDateTime payTime) {
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(ORDER_ID);
        event.setOrderNo("O202612040000000001");
        event.setPayTime(payTime);
        return event;
    }
}
