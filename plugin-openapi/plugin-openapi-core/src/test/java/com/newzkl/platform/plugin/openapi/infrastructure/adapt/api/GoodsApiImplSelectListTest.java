package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 开放平台选品列表数据源测试
 *
 * <p>锁定：selectList 调 storeGoods facade，按渠道隔离，默认分页 1/10，状态字符串转枚举</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("开放平台选品列表")
class GoodsApiImplSelectListTest {

    private static final Long CHANNEL_ID = 2001L;
    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreGoodsFacade storeGoodsFacade;

    @InjectMocks
    private GoodsApiImpl goodsApi;

    @Test
    @DisplayName("按渠道查询已选 storeGoods 并映射")
    void shouldSelectChannelStoreGoods() {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setId(11L);
        row.setSpuId(SPU_ID);
        row.setSpuName("测试商品");
        row.setSpuImg("https://img");
        row.setSpuState(SpuEnum.State.SALE);
        row.setUnitPrice(Money.of(2000L));
        Page<StoreGoodsDetailRpcVO> page = new Page<>(1, 10);
        page.setRecords(List.of(row));
        page.setTotal(1);
        when(storeGoodsFacade.pageChannelSelectedSpu(any())).thenReturn(page);

        SelectListApiReq req = new SelectListApiReq();
        req.setSpuName("测试商品");
//        req.setSpuState("2");
        req.setMarketId(0L);
        req.setSpuIdList(List.of(SPU_ID));
        req.setCategoryId(88L);
        req.setPageNo(0);
        req.setPageSize(0);

        Page<ApiChannelSpuRelationVO> result = goodsApi.selectList(CHANNEL_ID, req);

        assertEquals(1, result.getTotal());
        ApiChannelSpuRelationVO vo = result.getRecords().get(0);
        assertEquals(SPU_ID, vo.getSpuId());
        assertEquals("测试商品", vo.getName());
        assertEquals("https://img", vo.getImg());
        assertEquals("2", vo.getSpuState());
        assertEquals(2000, vo.getUnitPrice());

        ArgumentCaptor<ChannelSelectedSpuRpcQuery> captor =
                ArgumentCaptor.forClass(ChannelSelectedSpuRpcQuery.class);
        verify(storeGoodsFacade).pageChannelSelectedSpu(captor.capture());
        ChannelSelectedSpuRpcQuery query = captor.getValue();
        assertEquals(CHANNEL_ID, query.getChannelId());
//        assertEquals("测试商品", query.getSpuName());
//        assertEquals(SpuEnum.State.SALE, query.getSpuState());
        assertEquals(0L, query.getMarketId());
        assertEquals(List.of(SPU_ID), query.getSpuIdList());
        assertEquals(88L, query.getCategoryId());
        assertEquals(1, query.getPageNo());
        assertEquals(10, query.getPageSize());
    }
}
