package com.newzkl.platform.plugin.appmarket.model.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单业务来源契约测试
 *
 * <p>插件只认领自身 bizType, 参数解析失败一律返回 null 由调用方拦截</p>
 *
 * @author noah
 */
@DisplayName("订单业务来源契约")
class AppMarketOrderSourceTest {

    @Test
    @DisplayName("认领本插件业务类型")
    void claims_ownType() {
        assertTrue(AppMarketOrderBizSource.claims(AppMarketOrderBizSource.BIZ_TYPE));
    }

    @Test
    @DisplayName("非本插件业务类型不认领")
    void claims_otherType() {
        assertFalse(AppMarketOrderBizSource.claims("cci:activity"));
        assertFalse(AppMarketOrderBizSource.claims(""));
        assertFalse(AppMarketOrderBizSource.claims(null));
    }

    @Test
    @DisplayName("解析数字 appId")
    void parseAppId_number() {
        assertEquals(123L, AppMarketOrderBizSource.parseAppId("{\"appId\":123}"));
    }

    @Test
    @DisplayName("解析字符串 appId")
    void parseAppId_text() {
        assertEquals(456L, AppMarketOrderBizSource.parseAppId("{\"appId\":\"456\"}"));
    }

    @Test
    @DisplayName("缺少 appId 返回 null")
    void parseAppId_missing() {
        assertNull(AppMarketOrderBizSource.parseAppId("{\"other\":1}"));
    }

    @Test
    @DisplayName("非法 JSON 返回 null")
    void parseAppId_invalidJson() {
        assertNull(AppMarketOrderBizSource.parseAppId("not-json"));
    }

    @Test
    @DisplayName("空参数返回 null")
    void parseAppId_blank() {
        assertNull(AppMarketOrderBizSource.parseAppId(null));
        assertNull(AppMarketOrderBizSource.parseAppId(""));
    }
}
