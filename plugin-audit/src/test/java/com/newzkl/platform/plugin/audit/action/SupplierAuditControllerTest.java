package com.newzkl.platform.plugin.audit.action;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicySupport;
import com.newzkl.platform.base.biz.account.domain.policy.IdentityService;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SupplierAuditController} 列表页签兜底与通过编排委托测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器。重点锁定: 审核态兜底只在调用方未指定时生效;
 * {@code auditState=FAIL} 必须把 {@code state=INIT} 纳入 (拒绝后回 INIT), 否则「未通过」页签不可见;
 * pass 端点的跨域编排委托给 application 服务。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商审核控制器")
class SupplierAuditControllerTest {

    @Mock
    private IdentityService identityService;

    @Mock
    private PromiseAuditService promiseAuditService;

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
    private SupplierAuditController controller;

    @BeforeEach
    void setUp() {
        installSupplierPolicy(identityService);
        controller = new SupplierAuditController(promiseAuditService);
    }

    /**
     * 未指定审核态/状态时: 兜底三态 + 含 INIT (因兜底含 FAIL)
     */
    @Test
    @DisplayName("列表: 空条件兜底含 FAIL 三态, state 含 INIT")
    void pageDefaultFallback() {
        when(identityService.supplierAuditPage(any())).thenReturn(new Page<SupplierAuditRes>());

        controller.page(new SupplierQuery());

        SupplierQuery query = capturedQuery();
        assertEquals(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL),
                query.getAuditStateList());
        assertTrue(query.getStateList().containsAll(List.of(
                SupplierEnum.State.AUDITING, SupplierEnum.State.NORMAL, SupplierEnum.State.INIT)));
        assertEquals(3, query.getStateList().size());
    }

    /**
     * 指定 stateList 时不得覆盖 (前端显式筛选优先)
     */
    @Test
    @DisplayName("列表: 调用方显式 stateList 不被覆盖")
    void pageRespectsExplicitStateList() {
        when(identityService.supplierAuditPage(any())).thenReturn(new Page<SupplierAuditRes>());
        SupplierQuery query = new SupplierQuery();
        query.setStateList(List.of(SupplierEnum.State.NORMAL));

        controller.page(query);

        assertEquals(List.of(SupplierEnum.State.NORMAL), query.getStateList());
    }

    /**
     * 只查 FAIL 时 stateList 必须含 INIT, 否则拒绝后回 INIT 的行不可见
     */
    @Test
    @DisplayName("列表: auditState=FAIL 时 state 含 INIT")
    void pageFailIncludesInit() {
        when(identityService.supplierAuditPage(any())).thenReturn(new Page<SupplierAuditRes>());
        SupplierQuery query = new SupplierQuery();
        query.setAuditStateList(List.of(AuditEnum.State.FAIL));

        controller.page(query);

        assertTrue(query.getStateList().contains(SupplierEnum.State.INIT));
    }

    /**
     * 不查 FAIL 时 stateList 不应画蛇添足带上 INIT (未提交态不进审核台)
     */
    @Test
    @DisplayName("列表: 不含 FAIL 时 state 不含 INIT")
    void pageSuccessExcludesInit() {
        when(identityService.supplierAuditPage(any())).thenReturn(new Page<SupplierAuditRes>());
        SupplierQuery query = new SupplierQuery();
        query.setAuditStateList(List.of(AuditEnum.State.SUCCESS));

        controller.page(query);

        assertFalse(query.getStateList().contains(SupplierEnum.State.INIT));
        assertTrue(CollUtil.containsAll(query.getStateList(),
                List.of(SupplierEnum.State.AUDITING, SupplierEnum.State.NORMAL)));
    }

    /**
     * 审核通过端点委托 application 服务 (含保证金待缴单编排), 控制器不再直调 domain pass
     */
    @Test
    @DisplayName("审核通过: 委托 PromiseAuditService.supplierAuditPass")
    void passDelegates() {
        controller.pass(1001L);

        verify(promiseAuditService).supplierAuditPass(1001L);
    }

    /**
     * 取分页调用的查询条件
     *
     * @return 被 domain 接收的查询对象
     */
    private SupplierQuery capturedQuery() {
        ArgumentCaptor<SupplierQuery> captor = ArgumentCaptor.forClass(SupplierQuery.class);
        verify(identityService).supplierAuditPage(captor.capture());
        return captor.getValue();
    }
}
