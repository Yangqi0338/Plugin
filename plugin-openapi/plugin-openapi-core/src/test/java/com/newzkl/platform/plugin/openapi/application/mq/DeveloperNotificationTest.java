package com.newzkl.platform.plugin.openapi.application.mq;

import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeveloperNotificationTest {
    @Test
    void routeByPersistedPayloadAndFallbackToLegacyAddress() {
        DeveloperRes developer = new DeveloperRes();
        developer.setNotifyAddress("fallback");
        developer.setGoodsNotifyAddress("goods");
        developer.setOrderNotifyAddress("order");
        developer.setRefundNotifyAddress("refund");
        assertEquals("goods", DeveloperNotification.address(developer, "{\"eventType\":\"GOODS_METADATA_REFRESH\"}"));
        assertEquals("goods", DeveloperNotification.address(developer, "{\"spuIdList\":[1]}"));
        assertEquals("goods", DeveloperNotification.address(developer, "{\"spuId\":1}"));
        assertEquals("order", DeveloperNotification.address(developer, "{\"outOrderNo\":1}"));
        assertEquals("order", DeveloperNotification.address(developer, "{\"skuDeliverList\":[]}"));
        assertEquals("refund", DeveloperNotification.address(developer, "{\"refundId\":1,\"outOrderNo\":1}"));
        developer.setOrderNotifyAddress(" ");
        assertEquals("fallback", DeveloperNotification.address(developer, "{\"outOrderNo\":1}"));
        assertEquals("fallback", DeveloperNotification.address(developer, "{}"));
    }

    @Test
    void requirePositiveAcknowledgement() {
        assertTrue(DeveloperNotification.success("OK", 200));
        assertTrue(DeveloperNotification.success("{\"code\":200,\"data\":true}", 200));
        assertFalse(DeveloperNotification.success("{\"code\":200,\"data\":false}", 200));
        assertFalse(DeveloperNotification.success("{\"code\":200,\"success\":false}", 200));
        assertFalse(DeveloperNotification.success("not ok", 200));
        assertFalse(DeveloperNotification.success("ok", 503));
    }
}
