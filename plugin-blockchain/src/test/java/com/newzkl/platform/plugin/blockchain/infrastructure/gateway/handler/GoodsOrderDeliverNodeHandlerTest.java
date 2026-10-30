package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsOrderDeliverNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("物流发货节点: 事件固定 + 按 outOrderNo 查交易单组装")
class GoodsOrderDeliverNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderDeliverNodeHandler handler;

    /**
     * 构造单条结果的交易单分页
     */
    private Page<OrderRes> pageOf(OrderRes agg) {
        Page<OrderRes> page = new Page<>();
        page.setRecords(List.of(agg));
        return page;
    }

    @Test
    @DisplayName("事件声明为 order:delivery")
    void event_isOrderDelivery() {
        assertEquals("order:delivery", handler.event());
    }

    @Test
    @DisplayName("组装: bizType=LOGISTICS_DELIVERY, bizNo=outOrderNo, summary 含交易单号, 主体=供应商")
    void build_queriesOrderAndAssembles() {
        OrderRes agg = new OrderRes();
        agg.setOrderNo("OD20261028001");
        agg.setSupplierId(77L);
        when(orderQueryService.orderAggVOList(any())).thenReturn(pageOf(agg));
        String message = "{\"outOrderNo\":\"OD20261028001\",\"channelId\":9,"
                + "\"orderType\":\"MEMBER\",\"expressName\":\"顺丰速运\",\"expressNo\":\"SF123\"}";

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj(message));

        assertTrue(record.isPresent());
        assertEquals(BizType.LOGISTICS_DELIVERY, record.get().getBizType());
        assertEquals("OD20261028001", record.get().getBizNo());
        assertEquals("交易单 OD20261028001 已发货", record.get().getSummary());
        assertEquals(77L, record.get().getAccountId());
    }

    @Test
    @DisplayName("交易单据查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        Page<OrderRes> emptyPage = new Page<>();
        emptyPage.setRecords(List.of());
        when(orderQueryService.orderAggVOList(any())).thenReturn(emptyPage);

        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"OD20261028001\"}"));

        assertTrue(record.isEmpty());
    }

    @Test
    @DisplayName("负载缺 outOrderNo: 不命中不产生脏记录")
    void build_missingBizNo_returnsEmpty() {
        Optional<BlockEvidenceDTO> record = handler.build(JSONUtil.parseObj("{}"));

        assertTrue(record.isEmpty());
    }
}
