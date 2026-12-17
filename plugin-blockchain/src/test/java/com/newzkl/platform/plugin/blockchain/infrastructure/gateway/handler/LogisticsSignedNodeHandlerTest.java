package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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
 * {@code LogisticsSignedNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("物流签收节点: 事件固定 + bizNo=运单号 + 按 outOrderNo 回查交易单组装")
class LogisticsSignedNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private LogisticsSignedNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 LOGISTICS_SIGNED")
    void bizType_isLogisticsSigned() {
        assertEquals(BizType.LOGISTICS_SIGNED, handler.bizType());
    }

    @Test
    @DisplayName("组装: bizType=LOGISTICS_SIGNED, bizNo=运单号, 归属=供应商, summary 含交易单与包裹")
    void build_queriesOrderAndAssembles() {
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(88L, "DD2026001")));
        String message = "{\"expressNo\":\"YT778899\",\"outOrderNo\":\"OUT2026001\"}";

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj(message));

        ArgumentCaptor<OrderQuery> captor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderQueryService).orderAggVOList(captor.capture());
        assertEquals(List.of("OUT2026001"), captor.getValue().getOutOrderNoList());
        assertEquals(1, records.size());
        BlockEvidenceDTO record = records.get(0);
        assertEquals(BizType.LOGISTICS_SIGNED, record.getBizType());
        assertEquals("YT778899", record.getBizNo());
        assertEquals(PurseEnum.User.SUPPLIER.getCode(), record.getAccountType());
        assertEquals(88L, record.getAccountId());
        assertEquals("交易单 DD2026001 包裹 YT778899 已签收", record.getSummary());
    }

    @Test
    @DisplayName("交易单查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(new Page<>());

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"expressNo\":\"YT1\",\"outOrderNo\":\"OUT-X\"}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺 outOrderNo: 回查不了归属不产生脏记录")
    void build_missingOutOrderNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"expressNo\":\"YT1\"}"));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("交易单缺供应商归属: 跳过该角色不产生记录")
    void build_supplierMissing_returnsEmpty() {
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(orderPage(supplierOrder(null, "DD2026002")));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"expressNo\":\"YT2\",\"outOrderNo\":\"OUT2026002\"}"));

        assertTrue(records.isEmpty());
    }

    @Test
    @DisplayName("负载缺 expressNo: 不命中不产生脏记录")
    void build_missingExpressNo_returnsEmpty() {
        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"OUT2026001\"}"));

        assertTrue(records.isEmpty());
        verifyNoInteractions(orderQueryService);
    }

    @Test
    @DisplayName("交易单带渠道商归属: 供应商与渠道商各出一条存证, 渠道商记录归属 channelId")
    void build_channelOrder_emitsBothRoleRecords() {
        OrderRes order = supplierOrder(88L, "DD2026003");
        order.setChannelId(66L);
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(orderPage(order));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"expressNo\":\"YT3\",\"outOrderNo\":\"OUT2026003\"}"));

        assertEquals(2, records.size());
        BlockEvidenceDTO channelRecord = records.stream()
                .filter(r -> PurseEnum.User.CHANNEL.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals(BizType.LOGISTICS_SIGNED, channelRecord.getBizType());
        assertEquals("YT3", channelRecord.getBizNo());
        assertEquals(66L, channelRecord.getAccountId());
        assertEquals("DD2026003", channelRecord.getBizGroupNo());
        BlockEvidenceDTO supplierRecord = records.stream()
                .filter(r -> PurseEnum.User.SUPPLIER.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals(88L, supplierRecord.getAccountId());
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
