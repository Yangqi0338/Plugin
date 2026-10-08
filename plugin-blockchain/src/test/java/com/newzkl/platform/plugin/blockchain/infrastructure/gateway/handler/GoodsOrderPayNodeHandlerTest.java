package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.model.vo.OrderAggVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsOrderPayNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单支付节点: 事件固定 + 按 orderId 查交易单组装 + 上链成功回写订单")
class GoodsOrderPayNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private GoodsOrderPayNodeHandler handler;

    /**
     * 构造单条结果的交易单分页
     */
    private Page<OrderAggVO> pageOf(OrderAggVO agg) {
        Page<OrderAggVO> page = new Page<>();
        page.setRecords(List.of(agg));
        return page;
    }

    @Test
    @DisplayName("事件声明为 goodsorder:paysuccess")
    void event_isGoodsOrderPaySuccess() {
        assertEquals("goodsorder:paysuccess", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=ORDER_PAY, bizNo=orderId, summary 含交易单号与金额")
    void build_queriesOrderAndAssembles() {
        OrderVO orderVO = new OrderVO();
        orderVO.setOrderNo("OD20261006001");
        orderVO.setPayAmount(Money.of(new BigDecimal("12.34")));
        OrderAggVO agg = new OrderAggVO();
        agg.setOrderVO(orderVO);
        when(orderQueryService.orderAggVOList(any())).thenReturn(pageOf(agg));
        String message = "{\"orderId\":88,\"amount\":1234}";

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(EvidenceBizType.ORDER_PAY, record.get().getBizType());
        assertEquals("88", record.get().getBizNo());
        assertEquals("交易单 OD20261006001 支付成功，支付金额 12.34 元", record.get().getSummary());
    }

    @Test
    @DisplayName("交易单据查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        Page<OrderAggVO> emptyPage = new Page<>();
        emptyPage.setRecords(List.of());
        when(orderQueryService.orderAggVOList(any())).thenReturn(emptyPage);

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{\"orderId\":88}"));

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("负载缺 orderId: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{}"));

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("onSuccess: 按订单主键回写存证三字段 (状态码/编号/交易hash)")
    void onSuccess_marksOrderEvidence() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.ORDER_PAY);
        record.setBizNo("88");
        record.setEvidenceState(EvidenceStateEnum.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash("0x7ac2_f103");

        handler.onSuccess(record);

        verify(orderRepository).markEvidence(88L, EvidenceStateEnum.SUCCESS,
                "CKC-20261007-kw9x2pq4f7r", "0x7ac2_f103");
    }

    @Test
    @DisplayName("onSuccess: 伪存证交易 hash 为 null 照常透传")
    void onSuccess_nullChainTxHash_passesThrough() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.ORDER_PAY);
        record.setBizNo("88");
        record.setEvidenceState(EvidenceStateEnum.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash(null);

        assertDoesNotThrow(() -> handler.onSuccess(record));

        verify(orderRepository).markEvidence(88L, EvidenceStateEnum.SUCCESS,
                "CKC-20261007-kw9x2pq4f7r", null);
    }

    @Test
    @DisplayName("onSuccess: bizNo 非数字异常上抛 (不吞, 触发整体回滚重试)")
    void onSuccess_nonNumericBizNo_throws() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.ORDER_PAY);
        record.setBizNo("OD20261006001");
        record.setEvidenceState(EvidenceStateEnum.SUCCESS);
        record.setEvidenceNo("CKC-20261007-kw9x2pq4f7r");
        record.setChainTxHash("0x7ac2_f103");

        assertThrows(NumberFormatException.class, () -> handler.onSuccess(record));
    }
}
