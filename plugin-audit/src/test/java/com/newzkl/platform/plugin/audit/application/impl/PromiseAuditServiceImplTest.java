package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.account.domain.service.SupplierClientDomain;
import com.newzkl.platform.base.biz.account.model.dto.SupplierDTO;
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
    private SupplierClientDomain supplierClientDomain;

    private PromiseAuditServiceImpl promiseAuditService;

    @BeforeEach
    void setUp() {
        promiseAuditService = new PromiseAuditServiceImpl(promiseFlowDomain, supplierClientDomain);
    }

    /**
     * 审核通过: 先回写 supplier 主数据, 再按应付额建待缴单
     */
    @Test
    @DisplayName("审核通过: 先 supplierAuditPass 再按应付额建待缴单")
    void supplierAuditPassCreatesPending() {
        Money shouldPay = Money.of("5000");
        SupplierDTO supplier = new SupplierDTO();
        supplier.setShouldPromisePayAmount(shouldPay);
        when(supplierClientDomain.supplierBase(ACCOUNT_ID)).thenReturn(supplier);

        promiseAuditService.supplierAuditPass(ACCOUNT_ID);

        InOrder inOrder = inOrder(supplierClientDomain, promiseFlowDomain);
        inOrder.verify(supplierClientDomain).supplierAuditPass(ACCOUNT_ID);
        inOrder.verify(supplierClientDomain).supplierBase(ACCOUNT_ID);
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
        SupplierDTO supplier = new SupplierDTO();
        supplier.setShouldPromisePayAmount(null);
        when(supplierClientDomain.supplierBase(ACCOUNT_ID)).thenReturn(supplier);

        promiseAuditService.supplierAuditPass(ACCOUNT_ID);

        verify(supplierClientDomain).supplierAuditPass(ACCOUNT_ID);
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
        verify(supplierClientDomain).promisePayAuditSuccess(ACCOUNT_ID, Money.of("5000"));
    }
}
