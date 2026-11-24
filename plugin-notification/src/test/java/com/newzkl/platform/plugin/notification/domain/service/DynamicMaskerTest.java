package com.newzkl.platform.plugin.notification.domain.service;

import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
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
        // GOODS_CHAIN_DETAIL headKeep=2 tailKeep=4
        assertEquals("DD****0871", DynamicMasker.mask("DD12340871", DynamicEnum.Type.GOODS_CHAIN_DETAIL));
    }

    @Test
    @DisplayName("保留前3后4中间打码")
    void maskSpuCode() {
        // GOODS_CHAIN_SPU headKeep=3 tailKeep=4
        assertEquals("SPU***4567", DynamicMasker.mask("SPU1234567", DynamicEnum.Type.GOODS_CHAIN_SPU));
    }

    @Test
    @DisplayName("null 与空串返回原文")
    void maskEmpty() {
        assertEquals(null, DynamicMasker.mask(null, DynamicEnum.Type.PAY_CERT));
        assertEquals("", DynamicMasker.mask("", DynamicEnum.Type.PAY_CERT));
    }

    @Test
    @DisplayName("长度不足时保留尾部其余打码")
    void maskShort() {
        // PAY_CERT 2/4, 长度3不足保留位之和, 保留尾部1位
        assertEquals("**C", DynamicMasker.mask("ABC", DynamicEnum.Type.PAY_CERT));
        // GOODS_CHAIN_SPU 3/4, 长度4不足保留位之和, 保留尾部1位
        assertEquals("***D", DynamicMasker.mask("ABCD", DynamicEnum.Type.GOODS_CHAIN_SPU));
    }

    @Test
    @DisplayName("AI供应商账号ID保留前2后2")
    void maskAiAccountId() {
        // AI_IMAGE_SUPPLIER headKeep=2 tailKeep=2, 源串为账号 ID 字符串
        assertEquals("12****12", DynamicMasker.mask("12345612", DynamicEnum.Type.AI_IMAGE_SUPPLIER));
    }

    @Test
    @DisplayName("AI SPU展示码固定SPU前缀与后4位")
    void maskAiSpu() {
        // AI_IMAGE_MAIN_OPT 固定格式, 源串为商品 ID
        assertEquals("SPU****6243", DynamicMasker.mask("12346243", DynamicEnum.Type.AI_IMAGE_MAIN_OPT));
        assertEquals("SPU****6234", DynamicMasker.mask("6234", DynamicEnum.Type.AI_IMAGE_MAIN_OPT));
    }
}
