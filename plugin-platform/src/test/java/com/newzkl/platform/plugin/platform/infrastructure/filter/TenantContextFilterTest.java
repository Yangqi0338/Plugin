package com.newzkl.platform.plugin.platform.infrastructure.filter;

import com.newzkl.platform.base.biz.tenant.action.filter.TenantContextFilter;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.biz.tenant.infrastructure.config.TenantInitProperties;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 租户上下文过滤器测试
 *
 * @author KC
 */
class TenantContextFilterTest {

    private final TenantDomain tenantDomain = mock(TenantDomain.class);

    private final TenantContextFilter filter = new TenantContextFilter(tenantDomain, new TenantInitProperties());

    @AfterEach
    void clear() {
        TenantContext.clear();
        SecurityContextHolder.remove();
    }

    @Test
    void domainTakesPrecedenceOverFacadeTenantHeader() throws Exception {
        when(tenantDomain.resolveClientId("tenant.example.com")).thenReturn(7L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TokenConstants.TENANT_ID_HEADER, "9");
        request.addHeader(TokenConstants.FACADE_HEADER, "true");
        request.addHeader("Host", "tenant.example.com");
        AtomicReference<Long> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) -> seen.set(TenantContext.get()));

        assertEquals(7L, seen.get());
        assertNull(TenantContext.get());
        verify(tenantDomain).resolveClientId("tenant.example.com");
    }

    @Test
    void resolvesDomainWhenFacadeHeaderMissing() throws Exception {
        when(tenantDomain.resolveClientId("tenant.example.com")).thenReturn(7L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Host", "tenant.example.com");
        request.addHeader(TokenConstants.TENANT_ID_HEADER, "9");
        AtomicReference<Long> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) -> seen.set(TenantContext.get()));

        assertEquals(7L, seen.get());
        verify(tenantDomain).resolveClientId("tenant.example.com");
    }

    @Test
    void leavesContextEmptyWhenDomainUnknown() throws Exception {
        when(tenantDomain.resolveClientId("unknown.example.com")).thenReturn(null);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Host", "unknown.example.com");
        AtomicReference<Long> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) -> seen.set(TenantContext.get()));

        assertNull(seen.get());
        assertNull(TenantContext.get());
    }
}
