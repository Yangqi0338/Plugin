package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code ChannelSettleNodeHandler} 行为测试
 *
 * <p>纯 JUnit 5, 事件负载自包含不回查单据, 无外部依赖</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商结算分润节点: 事件自包含不回查, bizNo=订单id, 归属渠道商, 金额按元字符串解析")
class ChannelSettleNodeHandlerTest {

    private final ChannelSettleNodeHandler handler = new ChannelSettleNodeHandler();

    @Test
    @DisplayName("存证业务类型声明为 CHANNEL_SETTLE")
    void bizType_isChannelSettle() {
        assertEquals(BizType.CHANNEL_SETTLE, handler.bizType());
    }

    @Test
    @DisplayName("命中: 一条渠道商存证, bizNo=orderId, bizGroupNo=订单号, bizTime=负载 occurredAt, 摘要含订单号与金额")
    void build_assemblesChannelRecord() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"orderId\":9001,\"accountId\":66,\"settleOrderNo\":\"DD20261215001\",\"amount\":\"150.50\","
                        + "\"occurredAt\":\"2026-12-15 14:30:00\"}"));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.CHANNEL_SETTLE, record.getBizType());
        assertEquals("9001", record.getBizNo());
        assertEquals(State.WAIT, record.getEvidenceState());
        assertEquals(PurseEnum.User.CHANNEL.getCode(), record.getAccountType());
        assertEquals(66L, record.getAccountId());
        assertEquals("DD20261215001", record.getBizGroupNo());
        assertEquals("交易单 DD20261215001 渠道商结算分润入账, 结算金额 150.50 元", record.getSummary());
        assertEquals("2026-12-15 14:30:00", cn.hutool.core.date.DateUtil.format(record.getBizTime(), "yyyy-MM-dd HH:mm:ss"));

        JSONObject subject = JSONUtil.parseObj(record.getSubject());
        assertEquals(9001L, subject.getLong("orderId"));
        assertEquals("DD20261215001", subject.getStr("settleOrderNo"));
        assertEquals("150.50", subject.getStr("amount"));
    }

    @Test
    @DisplayName("负载缺 accountId: 不产生存证记录")
    void build_noAccountId_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{\"orderId\":9002,\"settleOrderNo\":\"DD20261215002\"}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺业务编号字段 orderId: 不产生存证记录")
    void build_noOrderId_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{\"accountId\":66,\"settleOrderNo\":\"DD20261215003\"}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺金额/订单号: 摘要金额按缺省展示, bizGroupNo 回落 bizNo, subject 不落")
    void build_missingOptionalFields_gracefulSummary() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"orderId\":9003,\"accountId\":66}"));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals("交易单 - 渠道商结算分润入账, 结算金额 - 元", record.getSummary());
        assertEquals("9003", record.getBizGroupNo());
        assertNull(record.getSubject());
        assertNull(record.getBizTime());
    }

    @Test
    @DisplayName("金额不可解析: 摘要按缺省展示不阻断组装")
    void build_invalidAmount_summaryFallback() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"orderId\":9004,\"accountId\":66,\"settleOrderNo\":\"DD20261215004\",\"amount\":\"abc\"}"));

        assertEquals(1, records.size());
        assertEquals("交易单 DD20261215004 渠道商结算分润入账, 结算金额 - 元", records.get(0).getSummary());
    }
}
