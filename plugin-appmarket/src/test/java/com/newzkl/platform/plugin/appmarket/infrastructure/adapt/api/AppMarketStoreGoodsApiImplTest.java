package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 铺货商品出站端口实现测试
 *
 * <p>锁定: 订单校验行查询不过滤上下架; 铺货富化只保留上架行, 下架与状态为空的行剔除; 空入参短路</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("铺货商品出站端口实现")
class AppMarketStoreGoodsApiImplTest {

    @Mock
    private StoreGoodsFacade storeGoodsFacade;

    @InjectMocks
    private AppMarketStoreGoodsApiImpl appMarketStoreGoodsApi;

    private StoreGoodsDetailRpcVO detail(Long goodsId, StoreGoodsEnum.State state) {
        StoreGoodsDetailRpcVO vo = new StoreGoodsDetailRpcVO();
        vo.setGoodsId(goodsId);
        vo.setState(state);
        return vo;
    }

    @Test
    @DisplayName("订单校验行: 不过滤上下架, 原样返回")
    void listOrderRowsByIds_shouldKeepAllStates() {
        when(storeGoodsFacade.listByIdList(any(StoreGoodsIdsRpcQuery.class))).thenReturn(List.of(
                detail(100L, StoreGoodsEnum.State.LISTED),
                detail(101L, StoreGoodsEnum.State.UNLISTED)));

        List<StoreGoodsDetailRpcVO> rows = appMarketStoreGoodsApi.listOrderRowsByIds(List.of(100L, 101L));

        assertEquals(2, rows.size());
    }

    @Test
    @DisplayName("订单校验行: 空入参短路不查铺货")
    void listOrderRowsByIds_emptyInput_shouldShortCircuit() {
        assertTrue(appMarketStoreGoodsApi.listOrderRowsByIds(List.of()).isEmpty());
        verifyNoInteractions(storeGoodsFacade);
    }

    @Test
    @DisplayName("只保留上架铺货行")
    void listDetailByGoodsIds_shouldKeepListedOnly() {
        when(storeGoodsFacade.listByIdList(any(StoreGoodsIdsRpcQuery.class))).thenReturn(List.of(
                detail(100L, StoreGoodsEnum.State.LISTED),
                detail(101L, StoreGoodsEnum.State.UNLISTED),
                detail(102L, null)));

        List<StoreGoodsDetailRpcVO> rows = appMarketStoreGoodsApi.listDetailByGoodsIds(
                List.of(100L, 101L, 102L));

        assertEquals(1, rows.size());
        assertEquals(100L, rows.get(0).getGoodsId());
    }

    @Test
    @DisplayName("空入参短路不查铺货")
    void listDetailByGoodsIds_emptyInput_shouldShortCircuit() {
        assertTrue(appMarketStoreGoodsApi.listDetailByGoodsIds(List.of()).isEmpty());
        verifyNoInteractions(storeGoodsFacade);
    }
}
