package com.newzkl.platform.plugin.audit.action;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import com.newzkl.platform.plugin.audit.domain.PromiseFlowDomain;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code PromiseAuditController} 列表页签兜底测试 (9308)
 *
 * <p>纯 JUnit 5 + Mockito。锁定: 默认审核列表兜底三态; 待缴页签 (pendingOnly=true) 不兜底,
 * 由 DAO 收敛 CUSTOM/FAIL; 显式 CUSTOM 单值筛选不被兜底覆盖。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("保证金审核控制器")
class PromiseAuditControllerTest {

    @Mock
    private PromiseAuditService promiseAuditService;

    @Mock
    private PromiseFlowDomain promiseFlowDomain;

    private PromiseAuditController controller;

    @BeforeEach
    void setUp() {
        controller = new PromiseAuditController(promiseAuditService, promiseFlowDomain);
    }

    /**
     * 默认审核列表: 无筛选条件时兜底待审核/通过/未通过三态
     */
    @Test
    @DisplayName("列表: 空条件兜底三态")
    void pageDefaultFallback() {
        when(promiseFlowDomain.promiseFlowPage(any())).thenReturn(new Page<PromiseFlow>());

        controller.page(new PromiseFlowQuery());

        PromiseFlowQuery query = capturedQuery();
        assertEquals(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL),
                query.getAuditStateList());
    }

    /**
     * 9308 待缴页签: pendingOnly=true 时不兜底三态 (DAO 按 CUSTOM/FAIL 收敛)
     */
    @Test
    @DisplayName("列表: 待缴页签不兜底三态")
    void pagePendingOnlyKeepsNoFallback() {
        when(promiseFlowDomain.promiseFlowPage(any())).thenReturn(new Page<PromiseFlow>());
        PromiseFlowQuery query = new PromiseFlowQuery();
        query.setPendingOnly(Boolean.TRUE);

        controller.page(query);

        PromiseFlowQuery captured = capturedQuery();
        assertNull(captured.getAuditStateList());
        assertEquals(Boolean.TRUE, captured.getPendingOnly());
    }

    /**
     * 显式查 CUSTOM 待缴单: 单值条件不被兜底覆盖
     */
    @Test
    @DisplayName("列表: 显式 auditState=CUSTOM 不被覆盖")
    void pageExplicitCustomNotOverridden() {
        when(promiseFlowDomain.promiseFlowPage(any())).thenReturn(new Page<PromiseFlow>());
        PromiseFlowQuery query = new PromiseFlowQuery();
        query.setAuditState(AuditEnum.State.CUSTOM);

        controller.page(query);

        PromiseFlowQuery captured = capturedQuery();
        assertNull(captured.getAuditStateList());
        assertEquals(AuditEnum.State.CUSTOM, captured.getAuditState());
    }

    /**
     * 取分页调用的查询条件
     *
     * @return 被 domain 接收的查询对象
     */
    private PromiseFlowQuery capturedQuery() {
        ArgumentCaptor<PromiseFlowQuery> captor = ArgumentCaptor.forClass(PromiseFlowQuery.class);
        verify(promiseFlowDomain).promiseFlowPage(captor.capture());
        return captor.getValue();
    }
}
