package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code GoodsOrderPayNodeHandler} 行为测试
 *
 * @author noah
 */
@DisplayName("订单支付节点: tag 固定 + orderId 提取 + 原文进 content")
class GoodsOrderPayNodeHandlerTest {

    private final GoodsOrderPayNodeHandler handler = new GoodsOrderPayNodeHandler();

    @Test
    @DisplayName("事件声明为 goodsorder:paysuccess")
    void event_isGoodsOrderPaySuccess() {
        assertEquals("goodsorder:paysuccess", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=ORDER_PAY, bizNo=orderId, content=原文")
    void build_extractsFields() {
        String message = "{\"orderId\":1001,\"amount\":9900}";

        Optional<BlockEvidenceDTO> record = handler.build(message, JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.ORDER_PAY.getCode(), record.get().getBizType());
        assertEquals("1001", record.get().getBizNo());
        assertEquals(message, record.get().getContent());
    }

    @Test
    @DisplayName("负载缺 orderId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = handler.build("{\"amount\":9900}", JSONUtil.parseObj("{\"amount\":9900}"));

        assertTrue(record.isEmpty());
    }
}
