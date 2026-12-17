package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code OrderPayNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单支付节点: 事件固定 + bizNo=订单id + 按负载 orderId 回查交易单组装, 供应商/渠道商各出一条")
class OrderPayNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderPayNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 ORDER_PAY")
    void bizType_isOrderPay() {
        assertEquals(BizType.ORDER_PAY, handler.bizType());
    }

    @Test
    @DisplayName("组装: 供应商+渠道商各一条, bizNo=orderId, bizGroupNo=交易单号, 摘要含支付金额")
    void build_channelOrder_emitsBothRoleRecords() {
        OrderRes order = orderOf(88L, 66L, "DD2026001");
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(orderPage(order));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"orderId\":1001}"));

        ArgumentCaptor<OrderQuery> captor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderQueryService).orderAggVOList(captor.capture());
        assertEquals(List.of(1001L), captor.getValue().getOrderIdList());
        assertEquals(2, records.size());
        BlockEvidenceDTO supplierRecord = records.stream()
                .filter(r -> PurseEnum.User.SUPPLIER.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals("1001", supplierRecord.getBizNo());
        assertEquals(88L, supplierRecord.getAccountId());
        assertEquals("DD2026001", supplierRecord.getBizGroupNo());
        assertEquals("交易单 DD2026001 支付成功，支付金额 99.90 元", supplierRecord.getSummary());
        // subject 快照: 前端自解析上链数据 (订单号+支付金额)
        assertEquals("{\"orderNo\":\"DD2026001\",\"payAmount\":\"99.90\"}", supplierRecord.getSubject());
        BlockEvidenceDTO channelRecord = records.stream()
                .filter(r -> PurseEnum.User.CHANNEL.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals(66L, channelRecord.getAccountId());
        assertEquals(supplierRecord.getSummary(), channelRecord.getSummary());
        assertEquals(supplierRecord.getSubject(), channelRecord.getSubject());
    }

    @Test
    @DisplayName("交易单查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(new Page<>());

        assertTrue(handler.build(JSONUtil.parseObj("{\"orderId\":1002}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺 orderId: 不命中不产生脏记录")
    void build_missingOrderId_returnsEmpty() {
        assertTrue(handler.build(JSONUtil.parseObj("{}")).isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    /**
     * 构造单记录分页
     */
    private Page<OrderRes> orderPage(OrderRes order) {
        Page<OrderRes> page = new Page<>();
        page.setRecords(List.of(order));
        return page;
    }

    /**
     * 构造最小交易单 (含支付金额)
     */
    private OrderRes orderOf(Long supplierId, Long channelId, String orderNo) {
        OrderRes order = new OrderRes();
        order.setSupplierId(supplierId);
        order.setChannelId(channelId);
        order.setOrderNo(orderNo);
        OrderAmountVO amount = new OrderAmountVO();
        amount.setPayAmount(Money.of("99.90"));
        order.setAmount(amount);
        return order;
    }
}
