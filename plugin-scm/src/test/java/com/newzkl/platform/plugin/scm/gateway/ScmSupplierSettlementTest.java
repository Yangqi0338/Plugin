package com.newzkl.platform.plugin.scm.gateway;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.account.facade.SupplierFacade;
import com.newzkl.platform.base.biz.order.infrastructure.adapt.api.SupplierApiImpl;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.plugin.scm.aop.ScmSupplierSettlementAspect;
import com.newzkl.platform.plugin.scm.aop.ScmSupplierAfterSaleAspect;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScmSupplierSettlementTest {

    @Test
    void orderSettlementUsesRemoteFacadeForSingleAndBatchQueries() {
        var config = new PlatformApiConfig();
        config.setBaseUrl("https://platform.invalid");
        config.setAppId("test-app");
        config.setAppSecret("test-secret");
        var gateway = new PlatformGateway();
        ReflectionTestUtils.setField(gateway, "apiConfig", config);
        ReflectionTestUtils.setField(gateway, "objectMapper", new ObjectMapper());
        var local = mock(SupplierFacade.class);
        var factory = new AspectJProxyFactory(local);
        factory.setInterfaces(SupplierFacade.class);
        factory.addAspect(new ScmSupplierSettlementAspect(gateway));
        var api = new SupplierApiImpl();
        ReflectionTestUtils.setField(api, "supplierFacade", factory.getProxy());
        try (var http = mockStatic(HttpUtil.class)) {
            var request = mock(HttpRequest.class, RETURNS_SELF);
            when(request.header(anyString(), anyString())).thenReturn(request);
            when(request.body(anyString())).thenReturn(request);
            var response = mock(HttpResponse.class);
            http.when(() -> HttpUtil.createPost("https://platform.invalid/api/v1/suppliers/settlement-configs"))
                    .thenReturn(request);
            when(request.execute()).thenReturn(response);
            when(response.isOk()).thenReturn(true);
            when(response.body()).thenReturn("""
                    {"success":true,"data":[{"id":"37","config":{"orderType":2,"orderTypeDay":3}}]}
                    """);
            assertEquals(SettleEnum.Type.COMPLETE_DELAY, api.settleOrderType(37L));
            assertEquals(3, api.settlementConfigBatch(List.of(37L)).getFirst().getConfig().getOrderTypeDay());
            when(response.body()).thenReturn("{\"success\":false}");
            assertThrows(BusinessException.class, () -> api.settleOrderType(37L));
            var orderFactory = new AspectJProxyFactory(api);
            orderFactory.addAspect(new ScmSupplierAfterSaleAspect(gateway));
            SupplierApi order = orderFactory.getProxy();
            http.when(() -> HttpUtil.createPost("https://platform.invalid/api/v1/suppliers/detail")).thenReturn(request);
            http.when(() -> HttpUtil.createPost("https://platform.invalid/api/v1/suppliers/refund-address")).thenReturn(request);
            when(response.body()).thenReturn("""
                    {"success":true,"data":{"id":"37","name":"供应商甲"}}
                    """, """
                    {"success":true,"data":{"id":37,"receiveAddressVO":{"shipAddress":"测试路"}}}
                    """, """
                    {"success":true,"data":{"id":38}}
                    """);
            assertEquals("供应商甲", order.getSupplierVO(37L).getName());
            assertEquals("测试路", order.supplierRefundVO(37L).getReceiveAddressVO().getShipAddress());
            assertThrows(BusinessException.class, () -> order.supplierRefundVO(37L));
            verifyNoInteractions(local);
        }
    }
}
