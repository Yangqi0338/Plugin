package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code ChannelSettleNodeHandler} 行为测试
 *
 * <p>直接实现节点接口的直读负载节点: 验证 业务编号提取/摘要组装/缺账号过滤 三分支</p>
 *
 * @author noah
 */
@DisplayName("渠道商分润结算节点: 直读负载组装, 缺账号不产生记录")
class ChannelSettleNodeHandlerTest {

    private final ChannelSettleNodeHandler handler = new ChannelSettleNodeHandler();

    @Test
    @DisplayName("事件键: 与发送方 MQ tag 字面量一致")
    void event_matchesTag() {
        assertEquals("finance:channel:income", handler.event());
    }

    @Test
    @DisplayName("负载齐全: bizNo=accountId, 摘要含结算单号与金额")
    void build_fullPayload_assemblesRecord() {
        JSONObject payload = new JSONObject()
                .set("accountId", "66")
                .set("settleOrderNo", "JS202608001")
                .set("amount", "1189449.3");

        Optional<BlockEvidenceDTO> record = handler.build(payload);

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.CHANNEL_SETTLE, record.get().getBizType());
        assertEquals("66", record.get().getBizNo());
        assertTrue(record.get().getSummary().contains("JS202608001"));
        assertTrue(record.get().getSummary().contains("1189449.3"));
    }

    @Test
    @DisplayName("缺 accountId: 返回 empty 不产生脏记录")
    void build_missingAccountId_returnsEmpty() {
        JSONObject payload = new JSONObject().set("settleOrderNo", "JS202608001");

        assertTrue(handler.build(payload).isEmpty());
    }

    @Test
    @DisplayName("缺单号/金额: 展示降级仍上链, 摘要容错不抛错")
    void build_missingFacts_stillRecords() {
        JSONObject payload = new JSONObject().set("accountId", "66");

        Optional<BlockEvidenceDTO> record = handler.build(payload);

        assertTrue(record.isPresent());
        assertEquals("66", record.get().getBizNo());
    }
}
