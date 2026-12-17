package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@code OrderDeliverNodeHandler} 行为测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("物流发货节点: 事件固定 + bizNo=发货单号 + 回查交易单组装, 供应商/渠道商各出一条")
class OrderDeliverNodeHandlerTest {

    @Mock
    private QueryService orderQueryService;

    @InjectMocks
    private OrderDeliverNodeHandler handler;

    @Test
    @DisplayName("存证业务类型声明为 LOGISTICS_DELIVERY")
    void bizType_isLogisticsDelivery() {
        assertEquals(BizType.LOGISTICS_DELIVERY, handler.bizType());
    }

    @Test
    @DisplayName("组装: 供应商+渠道商各一条, bizNo=发货单号, bizGroupNo=交易单号, 摘要含已发货")
    void build_channelOrder_emitsBothRoleRecords() {
        OrderRes order = orderOf(88L, 66L, "DD2026001");
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(orderPage(order));

        List<BlockEvidenceDTO> records = handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"FH2026001\"}"));

        assertEquals(2, records.size());
        BlockEvidenceDTO supplierRecord = records.stream()
                .filter(r -> PurseEnum.User.SUPPLIER.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals("FH2026001", supplierRecord.getBizNo());
        assertEquals(88L, supplierRecord.getAccountId());
        assertEquals("DD2026001", supplierRecord.getBizGroupNo());
        assertEquals("交易单 DD2026001 已发货", supplierRecord.getSummary());
        // subject 快照: 前端自解析上链数据 (订单号)
        assertEquals("{\"orderNo\":\"DD2026001\"}", supplierRecord.getSubject());
        BlockEvidenceDTO channelRecord = records.stream()
                .filter(r -> PurseEnum.User.CHANNEL.getCode().equals(r.getAccountType())).findFirst().orElseThrow();
        assertEquals(66L, channelRecord.getAccountId());
    }

    @Test
    @DisplayName("交易单查询为空: 不产生存证记录")
    void build_orderNotFound_returnsEmpty() {
        when(orderQueryService.orderAggVOList(org.mockito.ArgumentMatchers.any(OrderQuery.class)))
                .thenReturn(new Page<>());

        assertTrue(handler.build(JSONUtil.parseObj("{\"outOrderNo\":\"FH-X\"}")).isEmpty());
    }

    @Test
    @DisplayName("负载缺 outOrderNo: 不命中不产生脏记录")
    void build_missingOutOrderNo_returnsEmpty() {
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
     * 构造最小交易单
     */
    private OrderRes orderOf(Long supplierId, Long channelId, String orderNo) {
        OrderRes order = new OrderRes();
        order.setSupplierId(supplierId);
        order.setChannelId(channelId);
        order.setOrderNo(orderNo);
        return order;
    }
}
