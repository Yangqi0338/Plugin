package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitItemReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class OrderApiSelectedSkuTest {

    private final StoreGoodsFacade stores = mock(StoreGoodsFacade.class);
    private final OrderFacade orders = mock(OrderFacade.class);
    private final OrderApiImpl api = new OrderApiImpl();

    OrderApiSelectedSkuTest() {
        ReflectionTestUtils.setField(api, "storeGoodsFacade", stores);
        ReflectionTestUtils.setField(api, "orderFacade", orders);
    }

    @Test
    void submitAndFreightResolveSelectedSkuWithoutMutatingRequests() {
        ApiOrderSubmitItemReq item = item(200L);
        ApiOrderSubmitReq submit = new ApiOrderSubmitReq();
        submit.setOutOrderNo("scm-order");
        submit.setOrderGoodsList(List.of(item));
        ApiOrderFreightReq freight = new ApiOrderFreightReq();
        freight.setOrderGoodsList(List.of(item));
        when(stores.listSelectedSkuByIds(StoreGoodsIdsRpcQuery.of(42L, List.of(200L))))
                .thenReturn(List.of(skuRow(42L)));

        api.submit(42L, submit);
        api.freight(42L, freight);

        verify(orders).apiSubmitOrder(argThat(cmd -> cmd.getChannelId().equals(42L)
                && "scm-order".equals(cmd.getReq().getOutOrderNo())
                && cmd.getReq().getOrderGoodsList().getFirst().getSkuId().equals(20L)
                && cmd.getReq().getOrderGoodsList().getFirst().getCount().equals(2)));
        verify(orders).apiFreight(argThat(query -> query.getReq().getOrderGoodsList().getFirst().getSkuId().equals(20L)));
        assertEquals(200L, item.getSkuId());
    }

    @Test
    void rejectsForeignSelectionsAndRawSkuIdsBeforeCallingOrderFacade() {
        when(stores.listSelectedSkuByIds(StoreGoodsIdsRpcQuery.of(42L, List.of(200L))))
                .thenReturn(List.of(skuRow(43L)));
        ApiOrderSubmitReq submit = new ApiOrderSubmitReq();
        submit.setOrderGoodsList(List.of(item(200L)));
        ApiOrderFreightReq freight = new ApiOrderFreightReq();
        freight.setOrderGoodsList(List.of(item(20L)));

        assertThrows(BusinessException.class, () -> api.submit(42L, submit));
        assertThrows(BusinessException.class, () -> api.freight(42L, freight));
        verifyNoInteractions(orders);
    }

    private ApiOrderSubmitItemReq item(Long skuId) {
        ApiOrderSubmitItemReq item = new ApiOrderSubmitItemReq();
        item.setSkuId(skuId);
        item.setCount(2);
        return item;
    }

    private StoreGoodsDetailRpcVO skuRow(Long accountId) {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setId(200L);
        row.setSkuId(20L);
        row.setChannelId(accountId);
        row.setStoreId(accountId);
        row.setDataType(StoreGoodsEnum.Type.SKU);
        return row;
    }
}
