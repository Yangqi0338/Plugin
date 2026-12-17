package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code OrderSettleNodeHandler} 行为测试
 *
 * <p>按交易单号聚合拆条: 一订单一条存证, bizNo=结算单主键, bizGroupNo=该订单交易单号</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("结算打款完成节点: 事件固定 + 按订单明细拆条, bizGroupNo=交易单号, 同单多行金额合并")
class OrderSettleNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderSettleNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 ORDER_SETTLE")
    void bizType_isOrderSettle() {
        assertEquals(BizType.ORDER_SETTLE, handler.bizType());
    }

    @Test
    @DisplayName("拆条: 两订单各一条存证, bizNo=结算单主键, bizGroupNo=各自交易单号, 金额按行归属")
    void build_splitsPerOrder() {
        when(orderQueryService.settleOrderListByRecord(3001L)).thenReturn(List.of(
                settleRow("DD2026001", "150.00"),
                settleRow("DD2026002", "88.50")));
        String message = "{\"settleRecordId\":3001,\"supplierId\":88,\"settleAmount\":\"238.50\"}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(2, records.size());
        BlockEvidenceDTO first = records.get(0);
        assertEquals(BizType.ORDER_SETTLE, first.getBizType());
        assertEquals("3001", first.getBizNo());
        assertEquals("DD2026001", first.getBizGroupNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), first.getAccountType());
        assertEquals(88L, first.getAccountId());
        assertEquals("交易单 DD2026001 结算打款完成, 结算金额 150.00 元", first.getSummary());
        assertEquals("交易单 DD2026002 结算打款完成, 结算金额 88.50 元", records.get(1).getSummary());
        assertEquals("DD2026002", records.get(1).getBizGroupNo());
        // subject 快照: 前端自解析上链数据 (订单号+结算金额)
        assertEquals("{\"orderNo\":\"DD2026001\",\"settleAmount\":\"150.00\"}", first.getSubject());
        assertEquals("{\"orderNo\":\"DD2026002\",\"settleAmount\":\"88.50\"}", records.get(1).getSubject());
    }

    @Test
    @DisplayName("同订单多 SPU 行: 合并为一订单一条, 金额累加")
    void build_mergesRowsOfSameOrder() {
        when(orderQueryService.settleOrderListByRecord(3002L)).thenReturn(List.of(
                settleRow("DD2026003", "100.00"),
                settleRow("DD2026003", "50.00")));
        String message = "{\"settleRecordId\":3002,\"supplierId\":88}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(1, records.size());
        assertEquals("DD2026003", records.get(0).getBizGroupNo());
        assertEquals("交易单 DD2026003 结算打款完成, 结算金额 150.00 元", records.get(0).getSummary());
        assertEquals("{\"orderNo\":\"DD2026003\",\"settleAmount\":\"150.00\"}", records.get(0).getSubject());
    }

    @Test
    @DisplayName("明细为空: 不产生存证记录")
    void build_noRows_returnsEmpty() {
        when(orderQueryService.settleOrderListByRecord(3003L)).thenReturn(List.of());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"settleRecordId\":3003,\"supplierId\":88}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载与明细均缺供应商归属: 不产生存证记录")
    void build_supplierMissing_returnsEmpty() {
        SettleOrder row = settleRow("DD2026004", "10.00");
        row.setSupplierId(null);
        when(orderQueryService.settleOrderListByRecord(3004L)).thenReturn(List.of(row));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"settleRecordId\":3004}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("行缺交易单号或金额: 该行跳过, 不产生脏记录")
    void build_rowsMissingOrderNoOrAmount_skipped() {
        SettleOrder noOrderNo = settleRow(null, "10.00");
        SettleOrder noAmount = settleRow("DD2026005", null);
        when(orderQueryService.settleOrderListByRecord(3005L)).thenReturn(List.of(noOrderNo, noAmount));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"settleRecordId\":3005,\"supplierId\":88}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺 occurredAt: 业务发生时间回明细结算完成时刻")
    void build_occurredAtMissing_fallsBackToSettleTime() {
        SettleOrder row = settleRow("DD2026006", "10.00");
        LocalDateTime settleTime = LocalDateTime.of(2026, 11, 13, 10, 0);
        row.setSettleTime(settleTime);
        when(orderQueryService.settleOrderListByRecord(3006L)).thenReturn(List.of(row));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"settleRecordId\":3006,\"supplierId\":88}"));

        assertEquals(1, records.size());
        assertEquals(settleTime, records.get(0).getBizTime());
    }

    @Test
    @DisplayName("负载缺 settleRecordId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"supplierId\":88}"));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    /**
     * 构造最小结算行 (供应商归属默认 88)
     */
    private SettleOrder settleRow(String orderNo, String settleYuan) {
        SettleOrder row = new SettleOrder();
        row.setSupplierId(88L);
        row.setOrderNo(orderNo);
        row.setSettleMoney(settleYuan == null ? null : Money.of(settleYuan));
        return row;
    }
}
