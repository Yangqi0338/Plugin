package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
    private ISpuFacade spuFacade;
    @Mock
    private PurseFacade purseFacade;

    private SupplierCurrentValueApiImpl api;

    @BeforeEach
    void setUp() {
        api = new SupplierCurrentValueApiImpl(orderRepository, refundRepository, spuRepository,
                goodsRelationRepository, storeGoodsRepository);
        ReflectionTestUtils.setField(api, "spuFacade", spuFacade);
        ReflectionTestUtils.setField(api, "purseFacade", purseFacade);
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

        SupplierTodoCountInfo todo = api.todo(11L);

        assertEquals(3, todo.getWaitDeliveryCount());
        assertEquals(0, todo.getOperationTodoCount());
        assertEquals(0, todo.getNearTimeoutCount());
        assertEquals(5, todo.getPendingAfterSaleCount());
    }

    @Test
    @DisplayName("保证金与席位取钱包当前值")
    void shouldQueryPurseCurrentValues() {
        when(spuRepository.countOnShelfSku(11L)).thenReturn(2L);
        when(spuFacade.countSpu(any())).thenReturn(1L);
        when(spuRepository.listSelect(any())).thenReturn(List.of());
        PurseBalanceRpcVO promise = new PurseBalanceRpcVO();
        promise.setAmount(Money.of(100000L));
        PurseBalanceRpcVO seat = new PurseBalanceRpcVO();
        // amount = 剩余席位, totalAmount = 总席位; 已用 = 50 - 40
        seat.setAmount(Money.of(40));
        seat.setTotalAmount(Money.of(50));
        when(purseFacade.queryAccountPurse(any())).thenReturn(List.of(promise), List.of(seat));

        SupplierCurrentValueInfo current = api.current(11L);

        assertEquals(2, current.getOnShelfSkuCount());
        assertEquals(1, current.getPendingAuditSkuCount());
        assertEquals(Money.of(100000L), current.getDepositAmount());
        assertEquals(10, current.getSeatUsed());
        assertEquals(50, current.getSeatTotal());
    }
}
