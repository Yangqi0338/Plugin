package com.newzkl.platform.plugin.audit.domain.impl;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierPromiseRpcReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.plugin.audit.domain.adapt.repository.PromiseFlowRepository;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PromiseFlowDomainImpl} 待缴流水单测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。覆盖审核通过预建待缴单的字段、幂等与应付额未配置跳过,
 * 以及提交时复用待缴单 (不新增第二行) / 无待缴单才 insert。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("保证金流水领域服务")
class PromiseFlowDomainImplTest {

    private static final Long ACCOUNT_ID = 90001L;
    private static final Long FLOW_ID = 70001L;
    private static final Long PENDING_ID = 70000L;

    @Mock
    private PromiseFlowRepository promiseFlowRepository;

    @Mock
    private PurseFacade purseFacade;

    private PromiseFlowDomainImpl promiseFlowDomain;

    @BeforeEach
    void setUp() {
        promiseFlowDomain = new PromiseFlowDomainImpl(promiseFlowRepository);
        ReflectionTestUtils.setField(promiseFlowDomain, "purseFacade", purseFacade);
    }

    /**
     * 应付额有效时预建待缴单: CUSTOM + PENDING + 金额, 无支付方式/凭证
     */
    @Test
    @DisplayName("预建待缴单: 落 CUSTOM/PENDING 并返回主键")
    void createPendingFlowInserts() {
        when(promiseFlowRepository.pendingPromiseFlow(ACCOUNT_ID)).thenReturn(null);
        when(promiseFlowRepository.promiseFlowSave(any())).thenReturn(PENDING_ID);

        PromiseFlow created = promiseFlowDomain.createPendingFlow(ACCOUNT_ID, Money.of("5000"));

        ArgumentCaptor<PromiseFlow> captor = ArgumentCaptor.forClass(PromiseFlow.class);
        verify(promiseFlowRepository).promiseFlowSave(captor.capture());
        PromiseFlow saved = captor.getValue();
        assertEquals(PENDING_ID, created.getId());
        assertEquals(ACCOUNT_ID, saved.getAccountId());
        assertEquals(AccountEnum.Identity.SUPPLIER, saved.getIdentity());
        assertEquals(PaymentEnum.PromisePayType.PENDING, saved.getPromisePayType());
        assertEquals(Money.of("5000"), saved.getAmount());
        assertEquals(AuditEnum.State.CUSTOM, saved.getAuditState());
        assertNull(saved.getPayType());
        assertNull(saved.getCertificateUrl());
    }

    /**
     * 已有待缴单时直接返回, 不重复插入 (重复审核/重复调用幂等)
     */
    @Test
    @DisplayName("预建待缴单: 已存在则不重复插入")
    void createPendingFlowIdempotent() {
        PromiseFlow existing = pendingFlow();
        when(promiseFlowRepository.pendingPromiseFlow(ACCOUNT_ID)).thenReturn(existing);

        PromiseFlow created = promiseFlowDomain.createPendingFlow(ACCOUNT_ID, Money.of("5000"));

        assertSame(existing, created);
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
    }

    /**
     * 应付额未配置 (0/空) 时不建单, 返回 null, 不影响审核通过
     */
    @Test
    @DisplayName("预建待缴单: 应付额为 0 跳过")
    void createPendingFlowZeroAmount() {
        PromiseFlow created = promiseFlowDomain.createPendingFlow(ACCOUNT_ID, Money.ZERO);

        assertNull(created);
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
    }

    /**
     * 提交时已有待缴单: 复用更新为待审核 + 本次金额/类型/凭证, 不 insert
     */
    @Test
    @DisplayName("提交保证金: 复用待缴单更新, 不新增第二行")
    void submitReusesPendingFlow() {
        when(purseFacade.skipPromiseAudit()).thenReturn(false);
        when(promiseFlowRepository.reusablePromiseFlow(ACCOUNT_ID)).thenReturn(pendingFlow());

        PromiseFlow submitted = promiseFlowDomain.submitPromiseFlow(submitFlow());

        ArgumentCaptor<PromiseFlow> captor = ArgumentCaptor.forClass(PromiseFlow.class);
        verify(promiseFlowRepository).promiseFlowResubmit(captor.capture());
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
        PromiseFlow edit = captor.getValue();
        assertEquals(PENDING_ID, edit.getId());
        assertEquals(AuditEnum.State.AUDITING, edit.getAuditState());
        assertEquals(Money.of("5000"), edit.getAmount());
        assertEquals(PaymentEnum.PayType.Direct, edit.getPayType());
        assertEquals("cert.jpg", edit.getCertificateUrl());
        assertEquals(PENDING_ID, submitted.getId());
    }

    /**
     * 9307: 待缴单被拒 (auditState=FAIL) 后再次提交必须复用同一行, 置回 AUDITING 并清拒绝原因
     */
    @Test
    @DisplayName("提交保证金: 被拒单复用同一行, 置 AUDITING 并清拒绝原因")
    void submitReusesRefusedFlow() {
        PromiseFlow refused = pendingFlow();
        refused.setAuditState(AuditEnum.State.FAIL);
        refused.setAuditRefuseReason("凭证不清晰");
        when(purseFacade.skipPromiseAudit()).thenReturn(false);
        when(promiseFlowRepository.reusablePromiseFlow(ACCOUNT_ID)).thenReturn(refused);

        PromiseFlow submitted = promiseFlowDomain.submitPromiseFlow(submitFlow());

        ArgumentCaptor<PromiseFlow> captor = ArgumentCaptor.forClass(PromiseFlow.class);
        verify(promiseFlowRepository).promiseFlowResubmit(captor.capture());
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
        verify(promiseFlowRepository, never()).promiseFlowEdit(any());
        PromiseFlow edit = captor.getValue();
        assertEquals(PENDING_ID, edit.getId());
        assertEquals(AuditEnum.State.AUDITING, edit.getAuditState());
        assertEquals(Money.of("5000"), edit.getAmount());
        assertEquals("cert.jpg", edit.getCertificateUrl());
        // 拒绝原因由 repository.resubmit 的显式 UPDATE 置 null (单测在 repository 层校验)
        assertNull(edit.getAuditRefuseReason());
        assertEquals(PENDING_ID, submitted.getId());
    }

    /**
     * 提交时无待缴单: 原逻辑 insert
     */
    @Test
    @DisplayName("提交保证金: 无待缴单则 insert")
    void submitInsertsWithoutPending() {
        when(purseFacade.skipPromiseAudit()).thenReturn(false);
        when(promiseFlowRepository.reusablePromiseFlow(ACCOUNT_ID)).thenReturn(null);
        when(promiseFlowRepository.promiseFlowSave(any())).thenReturn(FLOW_ID);

        PromiseFlow submitted = promiseFlowDomain.submitPromiseFlow(submitFlow());

        verify(promiseFlowRepository).promiseFlowSave(any());
        verify(promiseFlowRepository, never()).promiseFlowResubmit(any());
        assertEquals(FLOW_ID, submitted.getId());
        assertEquals(AuditEnum.State.AUDITING, submitted.getAuditState());
    }

    /**
     * 跳过审核: 复用待缴单直接置通过并充值
     */
    @Test
    @DisplayName("提交保证金: 跳过审核时复用待缴单置 SUCCESS 并充值")
    void submitReusesPendingAndSkipsAudit() {
        when(purseFacade.skipPromiseAudit()).thenReturn(true);
        when(promiseFlowRepository.reusablePromiseFlow(ACCOUNT_ID)).thenReturn(pendingFlow());

        PromiseFlow submitted = promiseFlowDomain.submitPromiseFlow(submitFlow());

        verify(promiseFlowRepository).promiseFlowResubmit(any());
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
        verify(purseFacade).promiseRecharge(SupplierPromiseRpcReq.of(ACCOUNT_ID, Money.of("5000")));
        assertEquals(AuditEnum.State.SUCCESS, submitted.getAuditState());
    }

    /**
     * 9308: 供应商端待缴/最新流水查询直接委托仓储
     */
    @Test
    @DisplayName("供应商待缴查询: 委托仓储取待缴单与最新流水")
    void pendingAndLatestDelegateRepository() {
        PromiseFlow pending = pendingFlow();
        PromiseFlow latest = pendingFlow();
        when(promiseFlowRepository.pendingPromiseFlow(ACCOUNT_ID)).thenReturn(pending);
        when(promiseFlowRepository.latestPromiseFlow(ACCOUNT_ID)).thenReturn(latest);

        assertSame(pending, promiseFlowDomain.pendingFlow(ACCOUNT_ID));
        assertSame(latest, promiseFlowDomain.latestFlow(ACCOUNT_ID));
    }

    /**
     * 金额非正: 校验拦截, 不落库
     */
    @Test
    @DisplayName("提交保证金: 金额非正抛 PARAM")
    void submitRejectsNonPositiveAmount() {
        PromiseFlow flow = submitFlow();
        flow.setAmount(Money.ZERO);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> promiseFlowDomain.submitPromiseFlow(flow));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(promiseFlowRepository, never()).promiseFlowSave(any());
    }

    /**
     * 构造一条待缴单
     *
     * @return 待缴流水单
     */
    private PromiseFlow pendingFlow() {
        PromiseFlow flow = new PromiseFlow();
        flow.setId(PENDING_ID);
        flow.setAccountId(ACCOUNT_ID);
        flow.setAuditState(AuditEnum.State.CUSTOM);
        flow.setPromisePayType(PaymentEnum.PromisePayType.PENDING);
        flow.setAmount(Money.of("5000"));
        return flow;
    }

    /**
     * 构造供应商提交的保证金流水
     *
     * @return 保证金流水
     */
    private PromiseFlow submitFlow() {
        PromiseFlow flow = new PromiseFlow();
        flow.setAccountId(ACCOUNT_ID);
        flow.setIdentity(AccountEnum.Identity.SUPPLIER);
        flow.setPromisePayType(PaymentEnum.PromisePayType.PENDING);
        flow.setAmount(Money.of("5000"));
        flow.setPayType(PaymentEnum.PayType.Direct);
        flow.setCertificateUrl("cert.jpg");
        return flow;
    }
}
