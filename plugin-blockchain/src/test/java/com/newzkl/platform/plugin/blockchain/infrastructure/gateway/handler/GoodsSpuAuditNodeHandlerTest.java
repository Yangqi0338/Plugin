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
 * {@code GoodsSpuAuditNodeHandler} 行为测试
 *
 * @author noah
 */
@DisplayName("商品审核节点: 事件固定 + spuId 提取 + 原文进 content")
class GoodsSpuAuditNodeHandlerTest {

    private final GoodsSpuAuditNodeHandler handler = new GoodsSpuAuditNodeHandler();

    @Test
    @DisplayName("事件声明为 goods:spu:audit:pass")
    void event_isGoodsSpuAuditPass() {
        assertEquals("goods:spu:audit:pass", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=GOODS_AUDIT, bizNo=spuId, content=原文")
    void build_extractsFields() {
        String message = "{\"spuId\":9527,\"auditState\":2}";

        Optional<BlockEvidenceDTO> record = handler.build(message, JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.GOODS_AUDIT.getCode(), record.get().getBizType());
        assertEquals("9527", record.get().getBizNo());
        assertEquals(message, record.get().getContent());
    }

    @Test
    @DisplayName("负载缺 spuId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = handler.build("{\"auditState\":2}", JSONUtil.parseObj("{\"auditState\":2}"));

        assertTrue(record.isEmpty());
    }
}
