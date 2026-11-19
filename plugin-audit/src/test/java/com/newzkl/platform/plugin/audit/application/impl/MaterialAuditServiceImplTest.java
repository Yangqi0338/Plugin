package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.content.facade.model.MaterialAuditPageRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialAuditReq;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 素材审核应用编排回归
 */
class MaterialAuditServiceImplTest {

    private final MaterialAuditApi api = mock(MaterialAuditApi.class);
    private final MaterialAuditServiceImpl service = new MaterialAuditServiceImpl(api);

    @BeforeEach
    void setUp() {
        SecurityContextHolder.set(TokenConstants.DETAILS_ACCOUNT_ID, "7");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    void auditPageDefaultsToSubmittedFinishedStates() {
        MaterialAuditPageCommand command = new MaterialAuditPageCommand();
        command.setPageSize(20);

        service.page(command);

        ArgumentCaptor<MaterialAuditPageRpcQuery> query = ArgumentCaptor.forClass(MaterialAuditPageRpcQuery.class);
        verify(api).page(query.capture());
        assertThat(query.getValue().getAuditStateList()).containsExactly(1, 2, 3);
        assertThat(query.getValue().getPageNo()).isEqualTo(1);
        assertThat(query.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    void passAndRefuseDelegateMaterialAndReason() {
        service.pass(11L);
        service.refuse(12L, "内容不合规");

        ArgumentCaptor<MaterialAuditReq> pass = ArgumentCaptor.forClass(MaterialAuditReq.class);
        verify(api).pass(pass.capture());
        assertThat(pass.getValue().getMaterialId()).isEqualTo(11L);
        ArgumentCaptor<MaterialAuditReq> refuse = ArgumentCaptor.forClass(MaterialAuditReq.class);
        verify(api).refuse(refuse.capture());
        assertThat(refuse.getValue().getMaterialId()).isEqualTo(12L);
        assertThat(refuse.getValue().getReason()).isEqualTo("内容不合规");
    }
}
