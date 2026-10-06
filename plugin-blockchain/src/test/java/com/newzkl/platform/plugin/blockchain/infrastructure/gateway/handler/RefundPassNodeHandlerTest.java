package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * {@code RefundPassNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("退货审核节点: 事件固定 + 按售后单 ID 查单据组装")
class RefundPassNodeHandlerTest {

    @Mock
    private RefundRepository refundRepository;

    @InjectMocks
    private RefundPassNodeHandler handler;

    @Test
    @DisplayName("事件声明为 refund:pass")
    void event_isRefundPass() {
        assertEquals("refund:pass", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=REFUND_PASS, bizNo=售后单ID, summary 含售后单号与金额")
    void build_queriesRefundAndAssembles() {
        RefundDTO refund = new RefundDTO();
        refund.setCode("RF20261006001");
        refund.setOrderNo("OD20261006001");
        refund.setRefundAmount(Money.of(new BigDecimal("66.00")));
        when(refundRepository.refund(9L)).thenReturn(refund);
        String message = "{\"id\":9,\"refundState\":2}";

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.REFUND_PASS, record.get().getBizType());
        assertEquals("9", record.get().getBizNo());
        assertEquals("售后单 RF20261006001 审核通过，关联交易单 OD20261006001，退款金额 66.00 元", record.get().getSummary());
    }

    @Test
    @DisplayName("售后单据查询为空: 不产生存证记录")
    void build_refundNotFound_returnsEmpty() {
        when(refundRepository.refund(9L)).thenReturn(null);

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{\"id\":9}"));

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("负载缺售后单 ID: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{}"));

        assertTrue(record.isEmpty());
    }
}
