package com.newzkl.platform.plugin.notification.dynamic.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link DynamicMasker} 脱敏规则测试
 *
 * @author noah
 */
@DisplayName("动态展示码脱敏")
class DynamicMaskerTest {

    @Test
    @DisplayName("保留前2后4中间打码")
    void maskOrderNo() {
        assertEquals("DD****0871", DynamicMasker.mask("DD12340871", 2, 4));
    }

    @Test
    @DisplayName("保留前3后4中间打码")
    void maskSpuCode() {
        assertEquals("SPU***4567", DynamicMasker.mask("SPU1234567", 3, 4));
    }

    @Test
    @DisplayName("null 与空串返回原文")
    void maskEmpty() {
        assertEquals(null, DynamicMasker.mask(null, 2, 4));
        assertEquals("", DynamicMasker.mask("", 2, 4));
    }

    @Test
    @DisplayName("长度不足时保留尾部其余打码")
    void maskShort() {
        assertEquals("*BC", DynamicMasker.mask("ABC", 1, 2));
        assertEquals("**C", DynamicMasker.mask("ABC", 2, 4));
    }
}
