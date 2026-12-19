package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 当前值端口")
class MmtHomeCurrentValueApiImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private StoreAccountRepository storeAccountRepository;
    @Mock
    private SpuRepository spuRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private RefundRepository refundRepository;

    private MmtHomeCurrentValueApiImpl api;

    @BeforeEach
    void setUp() {
        api = new MmtHomeCurrentValueApiImpl(storeRepository, storeGoodsRepository, storeAccountRepository,
                spuRepository, orderRepository, refundRepository);
    }

    @Test
    @DisplayName("当前有效店铺数取全部未删除门店数，不依赖范围对象")
    void storeCountReturnsAllCurrentStores() {
        when(storeRepository.storeList(any()))
                .thenReturn(List.of(store(1L, 100L, "门店1"), store(2L, 200L, "门店2")))
                .thenReturn(null);
        assertEquals(2, api.storeCount());
        assertEquals(0, api.storeCount());
    }

    @Test
    @DisplayName("门店编号取门店主键且仅当前账号门店为自营")
    void storeBriefsBuildCodeAndSelfOperatedFlag() {
        StoreDTO own = store(1L, 100L, "自营门店");
        StoreDTO other = store(2L, 200L, "其它门店");
        when(storeRepository.storeList(any())).thenReturn(List.of(own, other));

        Map<Long, MmtStoreBrief> briefs = api.storeBriefs(List.of(1L, 2L), 100L);

        assertEquals(2, briefs.size());
        assertEquals("1", briefs.get(1L).getStoreCode());
        assertTrue(briefs.get(1L).getSelfOperated());
        assertEquals("2", briefs.get(2L).getStoreCode());
        assertFalse(briefs.get(2L).getSelfOperated());
    }

    @Test
    @DisplayName("空门店集合不查询仓库")
    void emptyStoreIdsReturnEmptyBriefs() {
        assertTrue(api.storeBriefs(List.of(), 100L).isEmpty());
        verifyNoInteractions(storeRepository);
    }

    @Test
    @DisplayName("门店会员数按门店客户关系统计口径取数")
    void memberCountUsesStoreAccountCount() {
        when(storeAccountRepository.storeAccountCount(anyList()))
                .thenReturn(Map.of(1L, 4))
                .thenReturn(null);

        assertEquals(Map.of(1L, 4), api.memberCount(List.of(1L, 1L, 2L)));
        assertTrue(api.memberCount(List.of(1L)).isEmpty());
        verify(storeAccountRepository, times(2)).storeAccountCount(anyList());
    }

    @Test
    @DisplayName("待发货与售后中按全量会员订单统计且不按渠道过滤")
    void countsWaitDeliveryAndRefundingMemberOrdersAcrossAllChannels() {
        when(orderRepository.orderCount(any(OrderQuery.class))).thenReturn(3);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(5);

        assertEquals(3, api.waitDeliveryOrderCount());
        assertEquals(5, api.refundingOrderCount());

        ArgumentCaptor<OrderQuery> orderQueryCaptor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderRepository).orderCount(orderQueryCaptor.capture());
        OrderQuery orderQuery = orderQueryCaptor.getValue();
        assertEquals(OrderEnum.OrderType.MEMBER, orderQuery.getOrderType());
        assertEquals(List.of(OrderEnum.State.WAIT_DELIVER), orderQuery.getOrderStateList());
        assertNull(orderQuery.getChannelIdList());

        ArgumentCaptor<RefundQuery> refundQueryCaptor = ArgumentCaptor.forClass(RefundQuery.class);
        verify(refundRepository).countRefund(refundQueryCaptor.capture());
        RefundQuery refundQuery = refundQueryCaptor.getValue();
        assertEquals(OrderEnum.OrderType.MEMBER, refundQuery.getOrderType());
        assertEquals(RefundEnum.State.getRefundingStates(), Set.copyOf(refundQuery.getRefundStateList()));
        assertEquals(7, refundQuery.getRefundStateList().size());
        assertNull(refundQuery.getChannelId());
    }

    @Test
    @DisplayName("待发货与售后中计数为空时按 0 返回")
    void treatsNullOrderAndRefundCountsAsZero() {
        when(orderRepository.orderCount(any(OrderQuery.class))).thenReturn(null);
        when(refundRepository.countRefund(any(RefundQuery.class))).thenReturn(null);

        assertEquals(0, api.waitDeliveryOrderCount());
        assertEquals(0, api.refundingOrderCount());
    }

    @Test
    @DisplayName("已超时按会员待发货主单、未发完 SKU 与最晚发货时间判定且按主单去重")
    void countsOverdueMemberOrdersByUndeliveredSkuDeadlineAndDedup() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 10, 0);
        OrderDTO overdue = order("O1", LocalDateTime.of(2026, 12, 9, 9, 0));
        OrderDTO boundary = order("O2", LocalDateTime.of(2026, 12, 10, 10, 0));
        OrderDTO delivered = order("O3", LocalDateTime.of(2026, 12, 9, 9, 0));
        OrderDTO closed = order("O4", LocalDateTime.of(2026, 12, 9, 9, 0));
        OrderDTO missingMaxDay = order("O5", LocalDateTime.of(2026, 12, 9, 9, 0));
        OrderDTO missingPayTime = order("O6", null);
        when(orderRepository.orderList(any(OrderQuery.class))).thenReturn(pageOf(
                overdue, boundary, delivered, closed, missingMaxDay, missingPayTime));
        when(orderRepository.skuOrderListByOrderNos(anyList())).thenReturn(List.of(
                skuOrder("O1", 101L, 2, 1, OrderEnum.State.WAIT_DELIVER),
                skuOrder("O1", 101L, 3, 0, OrderEnum.State.WAIT_DELIVER),
                skuOrder("O2", 102L, 1, 0, OrderEnum.State.WAIT_DELIVER),
                skuOrder("O3", 101L, 2, 2, OrderEnum.State.WAIT_DELIVER),
                skuOrder("O4", 101L, 2, 1, OrderEnum.State.CLOSE),
                skuOrder("O5", 103L, 1, 0, OrderEnum.State.WAIT_DELIVER),
                skuOrder("O6", 101L, 1, 0, OrderEnum.State.WAIT_DELIVER)));
        when(spuRepository.listSelect(any(SpuQuery.class))).thenReturn(List.of(
                spu(101L, 2), spu(102L, 2), spu(103L, null)));

        assertEquals(1, api.overdueOrderCount(now));

        ArgumentCaptor<OrderQuery> orderQueryCaptor = ArgumentCaptor.forClass(OrderQuery.class);
        verify(orderRepository).orderList(orderQueryCaptor.capture());
        OrderQuery orderQuery = orderQueryCaptor.getValue();
        assertEquals(OrderEnum.OrderType.MEMBER, orderQuery.getOrderType());
        assertEquals(List.of(OrderEnum.State.WAIT_DELIVER), orderQuery.getOrderStateList());
        assertNull(orderQuery.getChannelIdList());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> orderNosCaptor = ArgumentCaptor.forClass(List.class);
        verify(orderRepository).skuOrderListByOrderNos(orderNosCaptor.capture());
        assertTrue(orderNosCaptor.getValue().containsAll(List.of("O1", "O2", "O3", "O4", "O5")));
        assertFalse(orderNosCaptor.getValue().contains("O6"));

        ArgumentCaptor<SpuQuery> spuQueryCaptor = ArgumentCaptor.forClass(SpuQuery.class);
        verify(spuRepository).listSelect(spuQueryCaptor.capture());
        assertEquals(Set.of(101L, 102L, 103L), Set.copyOf(spuQueryCaptor.getValue().getIdList()));
    }

    @Test
    @DisplayName("商品售罄按已上架 SPU 铺货行与 SKU 库存合计口径计数，负库存计入，库存全空不计")
    void countsSoldOutListedSpuRowsBySkuStockSumIncludingNegativeStock() {
        StoreGoodsDTO zeroRowA = storeGoods(1L, 101L);
        StoreGoodsDTO zeroRowB = storeGoods(2L, 101L);
        StoreGoodsDTO negativeRow = storeGoods(3L, 102L);
        StoreGoodsDTO positiveRow = storeGoods(4L, 103L);
        StoreGoodsDTO nullStockRow = storeGoods(5L, 104L);
        when(storeGoodsRepository.queryDistributionsList(any(StoreGoodsQuery.class)))
                .thenReturn(List.of(zeroRowA, zeroRowB, negativeRow, positiveRow, nullStockRow));
        when(spuRepository.querySkuPage(any(SkuQuery.class))).thenReturn(pageOf(
                sku(101L, 5), sku(101L, -5),
                sku(102L, -2),
                sku(103L, 3),
                sku(104L, null)));

        assertEquals(3, api.soldOutGoodsCount());

        ArgumentCaptor<StoreGoodsQuery> storeGoodsQueryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(storeGoodsQueryCaptor.capture());
        StoreGoodsQuery query = storeGoodsQueryCaptor.getValue();
        assertEquals(StoreGoodsEnum.Type.SPU, query.getDataType());
        assertEquals(List.of(StoreGoodsEnum.State.LISTED), query.getStateList());
        assertNull(query.getChannelId());
        assertNull(query.getStoreIds());

        ArgumentCaptor<SkuQuery> skuQueryCaptor = ArgumentCaptor.forClass(SkuQuery.class);
        verify(spuRepository).querySkuPage(skuQueryCaptor.capture());
        assertEquals(Set.of(101L, 102L, 103L, 104L),
                Set.copyOf(skuQueryCaptor.getValue().getSpuIdList()));
    }

    private StoreDTO store(Long id, Long channelId, String name) {
        StoreDTO store = new StoreDTO();
        store.setId(id);
        store.setChannelId(channelId);
        store.setName(name);
        store.setLogo("logo-" + id);
        return store;
    }

    private OrderDTO order(String orderNo, LocalDateTime payTime) {
        OrderDTO order = new OrderDTO();
        order.setOrderNo(orderNo);
        order.setPayTime(payTime);
        return order;
    }

    private SkuOrderDTO skuOrder(String orderNo, Long spuId, Integer count, Integer deliverCount,
                                 OrderEnum.State state) {
        SkuOrderDTO skuOrder = new SkuOrderDTO();
        skuOrder.setOrderNo(orderNo);
        skuOrder.setSpuId(spuId);
        skuOrder.setCount(count);
        skuOrder.setDeliverCount(deliverCount);
        skuOrder.setOrderState(state);
        return skuOrder;
    }

    private SpuDTO spu(Long id, Integer maxDeliverDay) {
        SpuDTO spu = new SpuDTO();
        spu.setId(id);
        spu.setMaxDeliverDay(maxDeliverDay);
        return spu;
    }

    private StoreGoodsDTO storeGoods(Long id, Long spuId) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setId(id);
        row.setSpuId(spuId);
        return row;
    }

    private SkuDTO sku(Long spuId, Integer stock) {
        SkuDTO sku = new SkuDTO();
        sku.setSpuId(spuId);
        sku.setStock(stock);
        return sku;
    }

    @SafeVarargs
    private final <T> Page<T> pageOf(T... records) {
        Page<T> page = new Page<>(1, 10);
        page.setRecords(List.of(records));
        return page;
    }
}
