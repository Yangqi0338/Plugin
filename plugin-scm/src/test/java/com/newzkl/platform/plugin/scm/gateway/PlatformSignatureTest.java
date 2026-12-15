package com.newzkl.platform.plugin.scm.gateway;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.plugin.openapi.action.config.SignatureFilter;
import com.newzkl.platform.plugin.openapi.domain.DeveloperApi;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperAuthVO;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformSignatureTest {
    @Test
    void pendingPagePassesPlatformFilter() throws Exception {
        String uri = "/api/v1/spus/supplier/pending/page";
        PlatformApiConfig config = new PlatformApiConfig();
        config.setBaseUrl("https://platform.invalid");
        config.setAppId("test-app");
        config.setAppSecret("test-secret");
        PlatformGateway gateway = new PlatformGateway();
        ReflectionTestUtils.setField(gateway, "apiConfig", config);
        ReflectionTestUtils.setField(gateway, "objectMapper", new ObjectMapper());
        String url = config.getBaseUrl() + uri;
        HttpRequest outbound = spy(HttpUtil.createPost(url));
        HttpResponse response = mock(HttpResponse.class);
        when(response.isOk()).thenReturn(true);
        when(response.body()).thenReturn("{\"success\":true,\"data\":{\"records\":[]}}");
        doReturn(response).when(outbound).execute();
        try (var http = mockStatic(HttpUtil.class)) {
            http.when(() -> HttpUtil.createPost(url)).thenReturn(outbound);
            SpuPageReq query = new SpuPageReq();
            query.setSpuIdList(List.of(11L, 22L));
            assertNotNull(gateway.getSupplierPendingSpuPage(query));
        }
        MockHttpServletRequest inbound = new MockHttpServletRequest("POST", uri);
        inbound.setContent(outbound.bodyBytes());
        for (String key : List.of("appId", "timeStamp", "randomNumber", "sign")) {
            inbound.addHeader(key, outbound.header(key));
        }
        SignatureFilter filter = new SignatureFilter();
        ReflectionTestUtils.setField(filter, "developerApi", (DeveloperApi) id -> new DeveloperAuthVO(id, 7L, config.getAppSecret()));
        AtomicBoolean accepted = new AtomicBoolean();
        try {
            filter.doFilter(inbound, new MockHttpServletResponse(), (req, res) -> accepted.set(true));
            assertTrue(accepted.get());
        } finally {
            SecurityContextHolder.remove();
        }
    }
}
