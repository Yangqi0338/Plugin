package com.newzkl.platform.plugin.blockchain.model.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@code EvidenceBizType} 契约测试
 *
 * <p>数值码与事件键是线上契约: 断言用字面量钉死, 防止误改导致存量数据错位</p>
 *
 * @author noah
 */
@DisplayName("存证业务类型: 数值码 + 事件键契约钉死")
class EvidenceBizTypeTest {

    @Test
    @DisplayName("码值契约: 1 商品审核 / 2 订单支付 / 3 物流发货 / 4 供应商注册 / 5 渠道商注册 / 6 退货审核 / 7 渠道商分润结算 / 8 证书签发")
    void codes_areStable() {
        assertEquals(1, EvidenceBizType.GOODS_AUDIT.getCode());
        assertEquals(2, EvidenceBizType.ORDER_PAY.getCode());
        assertEquals(3, EvidenceBizType.LOGISTICS_DELIVERY.getCode());
        assertEquals(4, EvidenceBizType.SUPPLIER_REGISTER.getCode());
        assertEquals(5, EvidenceBizType.CHANNEL_REGISTER.getCode());
        assertEquals(6, EvidenceBizType.REFUND_PASS.getCode());
        assertEquals(7, EvidenceBizType.CHANNEL_SETTLE.getCode());
        assertEquals(8, EvidenceBizType.CERTIFICATE_ISSUE.getCode());
    }

    @Test
    @DisplayName("事件键契约: 与发送方 MQ tag 字面量一致")
    void events_areStable() {
        assertEquals("goods:spu:audit:pass", EvidenceBizType.GOODS_AUDIT.getEvent());
        assertEquals("goodsorder:paysuccess", EvidenceBizType.ORDER_PAY.getEvent());
        assertEquals("account:registered", EvidenceBizType.SUPPLIER_REGISTER.getEvent());
        assertEquals("account:registered", EvidenceBizType.CHANNEL_REGISTER.getEvent());
        assertEquals("refund:pass", EvidenceBizType.REFUND_PASS.getEvent());
        assertEquals("finance:channel:income", EvidenceBizType.CHANNEL_SETTLE.getEvent());
        assertEquals("certificate:issued", EvidenceBizType.CERTIFICATE_ISSUE.getEvent());
        assertEquals("order:delivery", EvidenceBizType.LOGISTICS_DELIVERY.getEvent());
        assertEquals("account:registered", EvidenceBizType.SUPPLIER_REGISTER.getEvent());
        assertEquals("account:registered", EvidenceBizType.CHANNEL_REGISTER.getEvent());
    }

    @Test
    @DisplayName("of: 码反查枚举, null/未知码返回 null")
    void of_resolvesCode() {
        assertEquals(EvidenceBizType.GOODS_AUDIT, EvidenceBizType.of(1));
        assertEquals(EvidenceBizType.LOGISTICS_DELIVERY, EvidenceBizType.of(3));
        assertEquals(EvidenceBizType.CERTIFICATE_ISSUE, EvidenceBizType.of(8));
        assertNull(EvidenceBizType.of(null));
        assertNull(EvidenceBizType.of(99));
    }
}
