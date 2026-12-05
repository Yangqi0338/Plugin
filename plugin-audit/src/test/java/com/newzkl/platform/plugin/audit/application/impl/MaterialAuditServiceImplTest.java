package com.newzkl.platform.plugin.audit.application.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 素材审核应用编排回归
 */
class MaterialAuditServiceImplTest {

    private final MaterialDomain materialDomain = mock(MaterialDomain.class);
    private final MaterialAuditServiceImpl service = new MaterialAuditServiceImpl(materialDomain);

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
        when(materialDomain.auditPage(any())).thenReturn(new Page<>());
        MaterialQuery query = new MaterialQuery();
        query.setPageSize(20);

        service.page(query);

        ArgumentCaptor<MaterialQuery> captor = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(materialDomain).auditPage(captor.capture());
        assertThat(captor.getValue().getAuditStateList()).containsExactly(
                AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL);
        assertThat(captor.getValue().getPageNo()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    void passAndRefuseDelegateMaterialAndReason() {
        service.pass(11L);
        service.refuse(12L, "内容不合规");

        verify(materialDomain).passAudit(11L);
        verify(materialDomain).refuseAudit(12L, "内容不合规");
    }
}
