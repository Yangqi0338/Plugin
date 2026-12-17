package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.impl.OrderDomainImpl;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderSkuPricingAspectTest {
    private final PlatformSpuDAO prices = mock(PlatformSpuDAO.class);
    private final PlatformSupplierDAO suppliers = mock(PlatformSupplierDAO.class);
    private final OrderDomainImpl target = mock(OrderDomainImpl.class);
    private final OrderCreateCommand command = new OrderCreateCommand();
    private final OrderGoodsCheckV2Res data = new OrderGoodsCheckV2Res();
    private OrderDomain orders;

    @BeforeEach
    void proxyOrderDomain() {
        var factory = new AspectJProxyFactory(target);
        factory.setInterfaces(OrderDomain.class);
        factory.addAspect(new OrderSkuPricingAspect(prices, suppliers));
        orders = factory.getProxy();
        command.setOrderType(OrderEnum.OrderType.CHANNEL);
        command.setChannelId(7L);
        command.setPlatformProcurement(true);
    }

    @Test
    void appliesLocalSkuPricesBeforeOrderAmountsAndSnapshotsAreBuilt() {
        var first = line(10L, 101L);
        var second = line(10L, 102L);
        data.setGoodsInfo(List.of(first, second));
        when(prices.skuPrices(List.of(10L))).thenReturn(Map.of(101L, Money.of("8.00"), 102L, Money.of("12.00")));
        when(target.createOrder(data, command)).thenAnswer(invocation -> {
            assertEquals(Money.of("8.00"), first.getSupplierPrice());
            assertEquals(Money.of("12.00"), second.getSupplierPrice());
            assertEquals(Money.of("12.00"), second.getSellPrice());
            assertEquals(Money.of("3.00"), second.getSkuSupplyPrice());
            return null;
        });
        orders.createOrder(data, command);
        verify(target).createOrder(data, command);
        verify(prices).skuPrices(List.of(10L));
    }

    @Test
    void keepsOwnChannelPriceAndFallsBackOnlyForLegacySpuInMixedOrder() {
        var own = line(11L, 111L);
        own.setSupplierId(42L);
        var legacy = line(12L, 121L);
        var priced = line(13L, 131L);
        data.setGoodsInfo(List.of(own, legacy, priced));
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(42L));
        when(prices.skuPrices(List.of(12L))).thenReturn(Map.of());
        when(prices.skuPrices(List.of(13L))).thenReturn(Map.of(131L, Money.of("9.00")));
        var spu = new PlatformSpuDO();
        spu.setPlatformSalePrice(Money.of("7.00"));
        when(prices.selectById(12L)).thenReturn(spu);
        orders.createOrder(data, command);
        assertEquals(Money.of("5.00"), own.getSupplierPrice());
        assertEquals(Money.of("5.00"), own.getSellPrice());
        assertEquals(Money.of("7.00"), legacy.getSupplierPrice());
        assertEquals(Money.of("9.00"), priced.getSupplierPrice());
        verify(prices, never()).skuPrices(List.of(11L));
    }

    @Test
    void missingSkuInPartiallyPricedSpuStopsOrderEvenWhenOnlyMissingSkuWasOrdered() {
        data.setGoodsInfo(List.of(line(10L, 102L)));
        when(prices.skuPrices(List.of(10L))).thenReturn(Map.of(101L, Money.of("8.00")));
        assertThrows(BusinessException.class, () -> orders.createOrder(data, command));
        verify(prices, never()).selectById(10L);
        verify(target, never()).createOrder(any(), any());
    }

    @Test
    void ordinaryChannelOrderDoesNotReadPlatformPrices() {
        command.setPlatformProcurement(false);
        data.setGoodsInfo(List.of(line(10L, 101L)));
        orders.createOrder(data, command);
        verifyNoInteractions(prices, suppliers);
        verify(target).createOrder(data, command);
    }

    private StoreGoodsDetailRpcVO line(Long spuId, Long skuId) {
        var line = new StoreGoodsDetailRpcVO();
        line.setSpuId(spuId);
        line.setSkuId(skuId);
        line.setOutSkuId("999");
        line.setSupplierId(41L);
        line.setSkuSupplyPrice(Money.of("3.00"));
        line.setSupplierPrice(Money.of("5.00"));
        line.setSellPrice(Money.of("5.00"));
        return line;
    }
}
