package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code OrderReceiveNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单确认收货节点: 复用 order:state 事件 + 按 newState=DOWN_RECEIVE 过滤 + 回查交易单组装")
class OrderReceiveNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderReceiveNodeHandler handler;

    @Test
    @DisplayName("事件声明为 order:state")
    void event_isOrderState() {
        assertEquals("order:state", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=ORDER_RECEIVE, bizNo=outOrderNo, 归属=供应商, summary 含交易单号")
    void build_downReceive_assembles() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(88L, "DD2026001")));
        int downReceive = OrderEnum.State.DOWN_RECEIVE.getCode();
        String message = "{\"outOrderNo\":\"OUT2026001\",\"newState\":" + downReceive + "}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        ArgumentCaptor<OrderQuery> captor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderQueryService).orderAggVOList(captor.capture());
        assertEquals(List.of("OUT2026001"), captor.getValue().getOutOrderNoList());
        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.ORDER_RECEIVE, record.getBizType());
        assertEquals("OUT2026001", record.getBizNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(88L, record.getAccountId());
        assertEquals("交易单 DD2026001 已确认收货", record.getSummary());
    }

    @Test
    @DisplayName("非确认收货迁移 (如待收货前迁移): 前置短路不查库不产生记录")
    void build_otherStateTransition_skipsWithoutQuery() {
        int otherState = OrderEnum.State.DOWN_RECEIVE.getCode() + 100;
        String message = "{\"outOrderNo\":\"OUT2026001\",\"newState\":" + otherState + "}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("负载缺 newState: 同非确认收货处理")
    void build_missingNewState_skips() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"OUT2026001\"}"));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("交易单查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class))).thenReturn(new Page<>());
        int downReceive = OrderEnum.State.DOWN_RECEIVE.getCode();

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"OUT-X\",\"newState\":" + downReceive + "}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("交易单缺供应商归属: 跳过该角色不产生记录")
    void build_supplierMissing_returnsEmpty() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(null, "DD2026002")));
        int downReceive = OrderEnum.State.DOWN_RECEIVE.getCode();

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"OUT2026002\",\"newState\":" + downReceive + "}"));

        assertTrue(records.isEmpty());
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
     * 构造最小交易单
     */
    private OrderRes supplierOrder(Long supplierId, String orderNo) {
        OrderRes order = new OrderRes();
        order.setSupplierId(supplierId);
        order.setOrderNo(orderNo);
        return order;
    }
}
