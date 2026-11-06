package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseVO;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("供应商当前值端口")
class SupplierCurrentValueApiImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private SpuRepository spuRepository;
    @Mock
    private GoodsRelationRepository goodsRelationRepository;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private AccountPurseDomain accountPurseDomain;

    private SupplierCurrentValueApiImpl api;

    @BeforeEach
    void setUp() {
        api = new SupplierCurrentValueApiImpl(orderRepository, refundRepository, spuRepository,
                goodsRelationRepository, storeGoodsRepository, accountPurseDomain);
    }

    @Test
    @DisplayName("账号缺失返回全 0")
    void shouldFailClosedWhenSupplierMissing() {
        SupplierTodoCountInfo todo = api.todo(null);
        assertEquals(0, todo.getWaitDeliveryCount());
        SupplierCurrentValueInfo current = api.current(null);
        assertEquals(0, current.getOnShelfSkuCount());
    }

    @Test
    @DisplayName("待办直查订单/售后当前值")
    void shouldQueryTodoCounts() {
        when(orderRepository.orderCount(any())).thenReturn(3);
        when(refundRepository.countRefund(any())).thenReturn(5);
        when(orderRepository.orderList(any())).thenReturn(new Page<>());

        SupplierTodoCountInfo todo = api.todo(11L);

        assertEquals(3, todo.getWaitDeliveryCount());
        assertEquals(0, todo.getOperationTodoCount());
        assertEquals(0, todo.getNearTimeoutCount());
        assertEquals(5, todo.getPendingAfterSaleCount());
    }

    @Test
    @DisplayName("即将超时: 24 小时内到发货期限且未全部发货的订单数")
    void shouldCountNearTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now();
        Page<OrderDTO> orderPage = new Page<>();
        orderPage.setRecords(List.of(
                order("ORDER-NEAR", now.minusDays(2).minusHours(2)),
                order("ORDER-LATER", now.minusDays(1)),
                order("ORDER-OVERDUE", now.minusDays(5))));
        lenient().when(orderRepository.orderList(any())).thenReturn(orderPage);
        List<SkuOrderDTO> skuOrders = List.of(
                skuOrder("ORDER-NEAR", 10L, 1, 1),
                skuOrder("ORDER-NEAR", 11L, 2, 0),
                skuOrder("ORDER-LATER", 12L, 1, 0),
                skuOrder("ORDER-OVERDUE", 13L, 1, 0));
        lenient().when(orderRepository.skuOrderListByOrderNos(any())).thenReturn(skuOrders);
        List<SpuDTO> spus = List.of(spu(10L, 3), spu(11L, 3), spu(12L, 3), spu(13L, 3));
        lenient().when(spuRepository.listSelect(any())).thenReturn(spus);

        SupplierTodoCountInfo todo = api.todo(11L);

        assertEquals(2, todo.getNearTimeoutCount());
    }

    @Test
    @DisplayName("保证金与席位取钱包当前值")
    void shouldQueryPurseCurrentValues() {
        when(spuRepository.countOnShelfSku(11L)).thenReturn(2L);
        when(spuRepository.countSpu(any())).thenReturn(1L);
        when(spuRepository.listSelect(any())).thenReturn(List.of());
        AccountPurseVO promise = new AccountPurseVO();
        promise.setAmount(Money.of(100000L));
        AccountPurseVO seat = new AccountPurseVO();
        // amount = 剩余席位, totalAmount = 总席位; 已用 = 50 - 40
        seat.setAmount(Money.of(40));
        seat.setTotalAmount(Money.of(50));
        when(accountPurseDomain.queryAccountPurse(any())).thenReturn(List.of(promise), List.of(seat));

        SupplierCurrentValueInfo current = api.current(11L);

        assertEquals(2, current.getOnShelfSkuCount());
        assertEquals(1, current.getPendingAuditSkuCount());
        assertEquals(Money.of(100000L), current.getDepositAmount());
        assertEquals(10, current.getSeatUsed());
        assertEquals(50, current.getSeatTotal());
    }

    private OrderDTO order(String orderNo, LocalDateTime payTime) {
        OrderDTO order = new OrderDTO();
        order.setOrderNo(orderNo);
        order.setPayTime(payTime);
        return order;
    }

    private SkuOrderDTO skuOrder(String orderNo, Long spuId, Integer count, Integer deliverCount) {
        SkuOrderDTO skuOrder = new SkuOrderDTO();
        skuOrder.setOrderNo(orderNo);
        skuOrder.setSpuId(spuId);
        skuOrder.setCount(count);
        skuOrder.setDeliverCount(deliverCount);
        skuOrder.setOrderState(OrderEnum.State.WAIT_DELIVER);
        return skuOrder;
    }

    private SpuDTO spu(Long spuId, Integer maxDeliverDay) {
        SpuDTO spu = new SpuDTO();
        spu.setId(spuId);
        spu.setMaxDeliverDay(maxDeliverDay);
        return spu;
    }
}
