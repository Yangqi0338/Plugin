package com.newzkl.platform.plugin.appmarket.domain.service.impl;

import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.plugin.appmarket.domain.adapt.api.AppMarketPurseApi;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketRewardPlanRepository;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardPlanDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardRuleTemplateConfig;
import com.newzkl.platform.plugin.appmarket.model.dto.CciRewardInstallment;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 奖励发放与幂等测试
 *
 * <p>覆盖金豆即时入账、CCI 换算后入账、零数量标记已发、失败留待重试、
 * 重试复用已落库数量不二次换算、下一笔到期推算</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("奖励发放与幂等")
class AppMarketRewardIssueDomainTest {

    private static final Long PLAN_ID = 91L;
    private static final Long BENEFIT_ID = 1001L;
    private static final String RECORD_NO = "AMR7001-300-2-0-2-1";

    @Mock
    private AppMarketRewardPlanRepository appMarketRewardPlanRepository;
    @Mock
    private AppMarketPurseApi appMarketPurseApi;
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    @InjectMocks
    private AppMarketRewardIssueDomainImpl appMarketRewardIssueDomain;

    @Test
    @DisplayName("金豆发放: 入余额科目并置已发放")
    void issue_jindou_creditsBalance() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.JINDOU, "5");
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        verify(appMarketPurseApi).purseAdd(RECORD_NO, BENEFIT_ID, PurseEnum.Type.BALANCE,
                PurseEnum.AlterType.APPMARKET_REWARD, plan.getInstallmentAmount());
        verify(appMarketRewardPlanRepository).markIssued(eq(PLAN_ID), any());
    }

    @Test
    @DisplayName("金豆发放失败: 计划保持待发放")
    void issue_jindouFailure_leftPending() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.JINDOU, "5");
        org.mockito.Mockito.doThrow(new IllegalStateException("钱包不可用"))
                .when(appMarketPurseApi).purseAdd(any(), any(), any(), any(), any());

        assertThrows(IllegalStateException.class, () -> appMarketRewardIssueDomain.issue(plan));

        verify(appMarketRewardPlanRepository, never()).markIssued(anyLong(), any());
    }

    @Test
    @DisplayName("重复执行已发放计划: 不再入账")
    void issue_alreadyIssued_skips() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.JINDOU, "5");
        plan.setStatus(AppMarketEnum.PlanStatus.ISSUED);

        assertFalse(appMarketRewardIssueDomain.issue(plan));

        verify(appMarketPurseApi, never()).purseAdd(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("CCI 发放: 换算数量与单价落行后入 CCI币账户, 并推算下一笔到期")
    void issue_cci_convertAndCredit() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.CCI, "10");
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(new BigDecimal("560.00"));
        res.setUnitPrice(new BigDecimal("1.42857143"));
        when(cciIncomeDomain.convert(any())).thenReturn(res);
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);
        AppMarketRewardPlanDTO next = plan(AppMarketEnum.RewardKind.CCI, "10");
        next.setId(92L);
        next.setSeq(2);
        when(appMarketRewardPlanRepository.getNextPlan(plan)).thenReturn(next);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        ArgumentCaptor<CciIncomeConvertReq> reqCaptor = ArgumentCaptor.forClass(CciIncomeConvertReq.class);
        verify(cciIncomeDomain).convert(reqCaptor.capture());
        assertEquals(RECORD_NO, reqCaptor.getValue().getRecordNo());
        assertEquals(plan.getInstallmentAmount(), reqCaptor.getValue().getAmount());
        verify(appMarketRewardPlanRepository).updateCciResult(PLAN_ID, Money.of("560.00"),
                new BigDecimal("1.42857143"));
        verify(appMarketPurseApi).purseAdd(RECORD_NO, BENEFIT_ID, PurseEnum.Type.CCI_COIN,
                PurseEnum.AlterType.APPMARKET_REWARD, Money.of("560.00"));
        ArgumentCaptor<LocalDateTime> dueCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(appMarketRewardPlanRepository).updateDueTime(eq(92L), dueCaptor.capture());
        LocalDateTime dueTime = dueCaptor.getValue();
        assertTrue(dueTime.isAfter(LocalDateTime.now().plusDays(29)));
        assertTrue(dueTime.isBefore(LocalDateTime.now().plusDays(31)));
    }

    @Test
    @DisplayName("CCI 发放: cci_quantity 为 DB NULL 哨兵时照常换算并入账")
    void issue_cciNullSentinel_convertAndCredit() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.CCI, "10");
        plan.setCciQuantity(Money.nullVal());
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(new BigDecimal("560.00"));
        res.setUnitPrice(new BigDecimal("1.42857143"));
        when(cciIncomeDomain.convert(any())).thenReturn(res);
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        verify(cciIncomeDomain).convert(any());
        verify(appMarketRewardPlanRepository).updateCciResult(PLAN_ID, Money.of("560.00"),
                new BigDecimal("1.42857143"));
        verify(appMarketPurseApi).purseAdd(RECORD_NO, BENEFIT_ID, PurseEnum.Type.CCI_COIN,
                PurseEnum.AlterType.APPMARKET_REWARD, Money.of("560.00"));
    }

    @Test
    @DisplayName("CCI 换算 0.00: 不产生钱包账务, 照常置已发放")
    void issue_cciZeroQuantity_marksIssued() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.CCI, "10");
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(new BigDecimal("0.00"));
        res.setUnitPrice(new BigDecimal("1.00000000"));
        when(cciIncomeDomain.convert(any())).thenReturn(res);
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        verify(appMarketPurseApi, never()).purseAdd(any(), any(), any(), any(), any());
        verify(appMarketRewardPlanRepository).markIssued(eq(PLAN_ID), any());
    }

    @Test
    @DisplayName("CCI 重试: 复用已落库数量, 不二次换算")
    void issue_cciRetry_usesStoredQuantity() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.CCI, "10");
        plan.setCciQuantity(Money.of("8.50"));
        plan.setCciUnitPrice(new BigDecimal("1.17647059"));
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        verify(cciIncomeDomain, never()).convert(any());
        verify(appMarketPurseApi).purseAdd(RECORD_NO, BENEFIT_ID, PurseEnum.Type.CCI_COIN,
                PurseEnum.AlterType.APPMARKET_REWARD, Money.of("8.50"));
    }

    @Test
    @DisplayName("CCI 入账失败后重试: 用已落库数量完成入账")
    void issue_cciWalletFailure_retryWithStoredQuantity() {
        AppMarketRewardPlanDTO plan = plan(AppMarketEnum.RewardKind.CCI, "10");
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(new BigDecimal("8.50"));
        res.setUnitPrice(new BigDecimal("1.17647059"));
        when(cciIncomeDomain.convert(any())).thenReturn(res);
        org.mockito.Mockito.doThrow(new IllegalStateException("钱包不可用"))
                .when(appMarketPurseApi).purseAdd(any(), any(), any(), any(), any());

        assertThrows(IllegalStateException.class, () -> appMarketRewardIssueDomain.issue(plan));
        verify(appMarketRewardPlanRepository).updateCciResult(PLAN_ID, Money.of("8.50"),
                new BigDecimal("1.17647059"));
        verify(appMarketRewardPlanRepository, never()).markIssued(anyLong(), any());

        plan.setCciQuantity(Money.of("8.50"));
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);
        org.mockito.Mockito.reset(appMarketPurseApi);

        assertTrue(appMarketRewardIssueDomain.issue(plan));

        verify(cciIncomeDomain).convert(any());
        verify(appMarketPurseApi).purseAdd(RECORD_NO, BENEFIT_ID, PurseEnum.Type.CCI_COIN,
                PurseEnum.AlterType.APPMARKET_REWARD, Money.of("8.50"));
    }

    @Test
    @DisplayName("到期发放: 单笔失败不阻塞其他计划")
    void issueDueByOrder_isolatesFailure() {
        AppMarketRewardPlanDTO failed = plan(AppMarketEnum.RewardKind.JINDOU, "5");
        failed.setId(93L);
        AppMarketRewardPlanDTO ok = plan(AppMarketEnum.RewardKind.JINDOU, "6");
        when(appMarketRewardPlanRepository.listDueByOrderId(eq(7001L), any())).thenReturn(List.of(failed, ok));
        org.mockito.Mockito.doThrow(new IllegalStateException("钱包不可用"))
                .when(appMarketPurseApi).purseAdd(eq(RECORD_NO), eq(BENEFIT_ID), any(), any(), eq(failed.getInstallmentAmount()));
        when(appMarketRewardPlanRepository.markIssued(eq(PLAN_ID), any())).thenReturn(true);
        when(appMarketRewardPlanRepository.markIssued(eq(93L), any())).thenReturn(true);

        int issued = appMarketRewardIssueDomain.issueDueByOrder(7001L);

        assertEquals(1, issued);
        verify(appMarketRewardPlanRepository).markIssued(eq(PLAN_ID), any());
    }

    private AppMarketRewardPlanDTO plan(AppMarketEnum.RewardKind kind, String installmentYuan) {
        CciRewardInstallment first = new CciRewardInstallment();
        first.setSeq(1);
        first.setDelayDays(0);
        first.setRatio(new BigDecimal("100"));
        CciRewardInstallment second = new CciRewardInstallment();
        second.setSeq(2);
        second.setDelayDays(30);
        second.setRatio(new BigDecimal("100"));
        AppMarketRewardRuleTemplateConfig snapshot = new AppMarketRewardRuleTemplateConfig();
        snapshot.setJindouRatio(new BigDecimal("100"));
        snapshot.setCciRules(List.of(first, second));
        AppMarketRewardPlanDTO plan = new AppMarketRewardPlanDTO();
        plan.setId(PLAN_ID);
        plan.setOrderId(7001L);
        plan.setAppId(300L);
        plan.setScopeType(AppMarketEnum.RewardScopeType.STORE_GOODS_NORMAL);
        plan.setRole(FissionEnum.Role.ORDER_USER);
        plan.setRewardKind(kind);
        plan.setSeq(1);
        plan.setInstallmentAmount(Money.of(installmentYuan));
        plan.setTotalAmount(Money.of("10"));
        plan.setBenefitAccountId(BENEFIT_ID);
        plan.setRecordNo(RECORD_NO);
        plan.setStatus(AppMarketEnum.PlanStatus.PENDING_ISSUE);
        plan.setDueTime(LocalDateTime.now().minusMinutes(1));
        plan.setRuleSnapshot(snapshot);
        return plan;
    }
}
