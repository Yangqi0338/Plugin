package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.policy.IdentityService;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.audit.domain.PromiseFlowDomain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.lang.reflect.Field;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PromiseAuditServiceImpl} 审核通过后置保证金待缴单编排测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。锁定编排顺序:
 * 先 supplier 审核通过 (CAS), 再读应付保证金, 最后预建/复用待缴单。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("保证金审核应用服务")
class PromiseAuditServiceImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private PromiseFlowDomain promiseFlowDomain;

    @Mock
    private IdentityService identityService;

    /**
     * 将 supplier 策略注册到静态策略表，模拟 Spring 启动后的状态
     *
     * @param policy 供应商策略
     */
    @SuppressWarnings("unchecked")
    private static void installSupplierPolicy(IdentityService policy) {
        try {
            Field field = AbsIdentityPolicySupport.class.getDeclaredField("POLICY_MAP");
            field.setAccessible(true);
            ((Map<AccountEnum.Identity, IdentityService>) field.get(null))
                    .put(AccountEnum.Identity.SUPPLIER, policy);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    private PromiseAuditServiceImpl promiseAuditService;

    @BeforeEach
    void setUp() {
        installSupplierPolicy(identityService);
        promiseAuditService = new PromiseAuditServiceImpl(promiseFlowDomain);
    }

    /**
     * 审核通过: 先回写 supplier 主数据, 再按应付额建待缴单
     */
    @Test
    @DisplayName("审核通过: 先 supplierAuditPass 再按应付额建待缴单")
    void supplierAuditPassCreatesPending() {
        Money shouldPay = Money.of("5000");
        SupplierVO supplier = new SupplierVO();
        supplier.setShouldPromisePayAmount(shouldPay);
        when(identityService.supplierBase(ACCOUNT_ID)).thenReturn(supplier);

        promiseAuditService.supplierAuditPass(ACCOUNT_ID);

        InOrder inOrder = inOrder(identityService, promiseFlowDomain);
        inOrder.verify(identityService).supplierAuditPass(ACCOUNT_ID);
        inOrder.verify(identityService).supplierBase(ACCOUNT_ID);
        ArgumentCaptor<Money> captor = ArgumentCaptor.forClass(Money.class);
        inOrder.verify(promiseFlowDomain).createPendingFlow(eq(ACCOUNT_ID), captor.capture());
        assertEquals(shouldPay, captor.getValue());
    }

    /**
     * 应付额未配置: 仍委托建单, domain 内部跳过 (审核通过不受影响)
     */
    @Test
    @DisplayName("审核通过: 应付额为空时仍委托建单, 由 domain 跳过")
    void supplierAuditPassWithoutAmount() {
        SupplierVO supplier = new SupplierVO();
        supplier.setShouldPromisePayAmount(null);
        when(identityService.supplierBase(ACCOUNT_ID)).thenReturn(supplier);

        promiseAuditService.supplierAuditPass(ACCOUNT_ID);

        verify(identityService).supplierAuditPass(ACCOUNT_ID);
        verify(promiseFlowDomain).createPendingFlow(ACCOUNT_ID, null);
    }

    /**
     * 保证金审核通过编排保持原行为 (domain 通过 + 主数据回写)
     */
    @Test
    @DisplayName("保证金审核通过: 流水通过 + 主数据回写")
    void passWritesBackSupplier() {
        com.newzkl.platform.plugin.audit.model.dto.PromiseFlow flow =
                new com.newzkl.platform.plugin.audit.model.dto.PromiseFlow();
        flow.setAccountId(ACCOUNT_ID);
        when(promiseFlowDomain.promiseFlow(70001L)).thenReturn(flow);
        when(promiseFlowDomain.promisePass(70001L)).thenReturn(Money.of("5000"));

        promiseAuditService.pass(70001L);

        verify(promiseFlowDomain).promisePass(70001L);
        verify(identityService).promisePayAuditSuccess(ACCOUNT_ID, Money.of("5000"));
    }

    /**
     * 9309: 保证金拒绝只落流水单, 主数据回写不带拒绝原因 (接口已去掉原因入参)
     */
    @Test
    @DisplayName("保证金审核拒绝: 拒绝原因只落流水, 主数据仅回写审核态")
    void refuseKeepsReasonOnFlowOnly() {
        com.newzkl.platform.plugin.audit.model.dto.PromiseFlow flow =
                new com.newzkl.platform.plugin.audit.model.dto.PromiseFlow();
        flow.setAccountId(ACCOUNT_ID);
        when(promiseFlowDomain.promiseFlow(70001L)).thenReturn(flow);

        promiseAuditService.refuse(70001L, "凭证不清晰");

        verify(promiseFlowDomain).promiseRefuse(70001L, "凭证不清晰");
        // 不再把保证金拒绝原因透传给 supplier 主数据
        verify(identityService).promisePayAuditFail(ACCOUNT_ID);
    }

    /**
     * 9308: 供应商待缴信息 = 应付额 + 当前待缴单 + 最新流水
     */
    @Test
    @DisplayName("待缴信息: 应付额取主数据, 待缴单/最新流水取流水域")
    void pendingAssemblesSupplierAndFlows() {
        Money shouldPay = Money.of("5000");
        SupplierVO supplier = new SupplierVO();
        supplier.setShouldPromisePayAmount(shouldPay);
        com.newzkl.platform.plugin.audit.model.dto.PromiseFlow pending =
                new com.newzkl.platform.plugin.audit.model.dto.PromiseFlow();
        pending.setId(70000L);
        com.newzkl.platform.plugin.audit.model.dto.PromiseFlow latest =
                new com.newzkl.platform.plugin.audit.model.dto.PromiseFlow();
        latest.setId(70001L);
        when(identityService.supplierBase(ACCOUNT_ID)).thenReturn(supplier);
        when(promiseFlowDomain.pendingFlow(ACCOUNT_ID)).thenReturn(pending);
        when(promiseFlowDomain.latestFlow(ACCOUNT_ID)).thenReturn(latest);

        com.newzkl.platform.plugin.audit.model.res.PromisePendingRes res =
                promiseAuditService.pending(ACCOUNT_ID);

        assertEquals(ACCOUNT_ID, res.getAccountId());
        assertEquals(shouldPay, res.getShouldPromisePayAmount());
        assertEquals(pending, res.getPendingFlow());
        assertEquals(latest, res.getLatestFlow());
    }
}
