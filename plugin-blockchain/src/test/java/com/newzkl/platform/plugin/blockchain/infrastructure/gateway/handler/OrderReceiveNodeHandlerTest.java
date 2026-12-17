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

import java.time.LocalDateTime;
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
@DisplayName("订单确认收货节点: 复用 order:state:record:msg 事件 + 按 afterOrderState=DOWN_RECEIVE 过滤 + 回查交易单组装")
class OrderReceiveNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderReceiveNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 ORDER_RECEIVE")
    void bizType_isOrderReceive() {
        assertEquals(BizType.ORDER_RECEIVE, handler.bizType());
    }

    @Test
    @DisplayName("组装: bizType=ORDER_RECEIVE, bizNo=orderNo, 归属=供应商, summary 含交易单号, 业务时间取负载 operateTime")
    void build_downReceive_assembles() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(88L, "DD2026001")));
        String message = "{\"orderNo\":\"DD2026001\",\"beforeOrderState\":\"WAIT_RECEIVE\","
                + "\"afterOrderState\":\"" + OrderEnum.State.DOWN_RECEIVE.name() + "\",\"operateTime\":1794709800000}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        ArgumentCaptor<OrderQuery> captor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderQueryService).orderAggVOList(captor.capture());
        assertEquals(List.of("DD2026001"), captor.getValue().getOrderNoList());
        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.ORDER_RECEIVE, record.getBizType());
        assertEquals("DD2026001", record.getBizNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(88L, record.getAccountId());
        assertEquals("交易单 DD2026001 已确认收货", record.getSummary());
        // subject 快照: 前端自解析上链数据 (订单号)
        assertEquals("{\"orderNo\":\"DD2026001\"}", record.getSubject());
        assertEquals(LocalDateTime.of(2026, 11, 15, 10, 30), record.getBizTime());
    }

    @Test
    @DisplayName("负载缺 operateTime: 业务时间回查单据确认收货时间")
    void build_missingOperateTime_fallsBackReceiveTime() {
        OrderRes order = supplierOrder(88L, "DD2026001");
        LocalDateTime receiveTime = LocalDateTime.of(2026, 11, 14, 18, 0);
        order.setReceiveTime(receiveTime);
        when(orderQueryService.orderAggVOList(any(OrderQuery.class))).thenReturn(orderPage(order));
        String message = "{\"orderNo\":\"DD2026001\",\"afterOrderState\":\"" + OrderEnum.State.DOWN_RECEIVE.name() + "\"}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertEquals(1, records.size());
        assertEquals(receiveTime, records.get(0).getBizTime());
    }

    @Test
    @DisplayName("非确认收货迁移 (如待收货前迁移): 前置短路不查库不产生记录")
    void build_otherStateTransition_skipsWithoutQuery() {
        String message = "{\"orderNo\":\"DD2026001\",\"afterOrderState\":\"" + OrderEnum.State.WAIT_DELIVER.name() + "\"}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("负载缺 afterOrderState: 同非确认收货处理")
    void build_missingAfterOrderState_skips() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"orderNo\":\"DD2026001\"}"));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("交易单查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class))).thenReturn(new Page<>());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"orderNo\":\"DD-X\",\"afterOrderState\":\"" + OrderEnum.State.DOWN_RECEIVE.name() + "\"}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("交易单缺供应商归属: 跳过该角色不产生记录")
    void build_supplierMissing_returnsEmpty() {
        when(orderQueryService.orderAggVOList(any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(null, "DD2026002")));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"orderNo\":\"DD2026002\",\"afterOrderState\":\"" + OrderEnum.State.DOWN_RECEIVE.name() + "\"}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("交易单带渠道商归属: 供应商与渠道商各出一条存证, 渠道商记录归属 channelId")
    void build_channelOrder_emitsBothRoleRecords() {
        OrderRes order = supplierOrder(88L, "DD2026003");
        order.setChannelId(66L);
        when(orderQueryService.orderAggVOList(any(OrderQuery.class))).thenReturn(orderPage(order));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(
                "{\"orderNo\":\"DD2026003\",\"afterOrderState\":\"" + OrderEnum.State.DOWN_RECEIVE.name() + "\"}"));

        assertEquals(2, records.size());
        BlockEvidenceDTO channelRecord = records.stream()
                .filter(r -> PurseEnum.User.CHANNEL.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals(BizType.ORDER_RECEIVE, channelRecord.getBizType());
        assertEquals("DD2026003", channelRecord.getBizNo());
        assertEquals(66L, channelRecord.getAccountId());
        assertEquals("交易单 DD2026003 已确认收货", channelRecord.getSummary());
        assertEquals("{\"orderNo\":\"DD2026003\"}", channelRecord.getSubject());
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
