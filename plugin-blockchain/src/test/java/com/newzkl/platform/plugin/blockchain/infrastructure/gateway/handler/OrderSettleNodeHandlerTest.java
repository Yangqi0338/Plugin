package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code OrderSettleNodeHandler} 行为测试
 *
 * <p>纯负载组装零依赖, 不引 Mock 直接驱动</p>
 *
 * @author noah
 */
@DisplayName("结算打款完成节点: 事件固定 + 纯负载组装, bizNo=结算单主键, 金额取负载元字符串")
class OrderSettleNodeHandlerTest {

    private final OrderSettleNodeHandler handler = new OrderSettleNodeHandler();

    @Test
    @DisplayName("事件声明为 order:settle:done")
    void event_isOrderSettleDone() {
        assertEquals("order:settle:done", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=ORDER_SETTLE, bizNo=结算单主键, 归属=供应商, summary 含金额元字符串")
    void build_assemblesFromPayload() {
        String message = "{\"settleRecordId\":3001,\"supplierId\":88,\"settleAmount\":\"150.00\"}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.ORDER_SETTLE, record.getBizType());
        assertEquals("3001", record.getBizNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(88L, record.getAccountId());
        assertEquals("结算单 3001 打款完成, 结算金额 150.00 元", record.getSummary());
    }

    @Test
    @DisplayName("负载缺供应商归属: 不产生存证记录")
    void build_missingSupplierId_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"settleRecordId\":3001}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺金额: summary 金额取未知占位不产生脏记录缺失")
    void build_missingAmount_placeholderSummary() {
        String message = "{\"settleRecordId\":3002,\"supplierId\":88}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(1, records.size());
        assertEquals("结算单 3002 打款完成, 结算金额 未知 元", records.get(0).getSummary());
    }

    @Test
    @DisplayName("负载缺 settleRecordId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"supplierId\":88}"));

        assertTrue(records.isEmpty());
    }
}
