package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuCategoryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.brand.service.BrandDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.sys.domain.service.RegionDomain;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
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
 * OpenAPI SKU 外部商品编码契约测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OpenAPI SKU 外部商品编码")
class GoodsApiImplSkuItemCodeTest {

    @Mock
    private SpuService spuService;
    @Mock
    private SpuDomain spuDomain;
    @Mock
    private SpuRepository spuRepository;
    @Mock
    private SpuCategoryService spuCategoryService;
    @Mock
    private MarketDomain marketDomain;
    @Mock
    private StoreGoodsFacade storeGoodsFacade;
    @Mock
    private BrandDomain brandDomain;
    @Mock
    private RegionDomain regionDomain;

    @InjectMocks
    private GoodsApiImpl goodsApi;

    @Test
    @DisplayName("SKU 列表: 编码进入精确查询并随响应返回")
    void skuList_shouldFilterAndReturnItemCode() {
        StoreGoodsDetailRpcVO selected = new StoreGoodsDetailRpcVO();
        selected.setSpuId(10L);
        when(storeGoodsFacade.listByIdList(any())).thenReturn(List.of(selected));
        SkuVO sku = new SkuVO();
        sku.setSpuId(10L);
        sku.setItemCode("MERCHANT-001");
        when(spuDomain.skuVOList(any())).thenReturn(List.of(sku));

        List<ApiSkuVO> result = goodsApi.skuList(1L, List.of(100L), "MERCHANT-001");

        ArgumentCaptor<SkuQuery> queryCaptor = ArgumentCaptor.forClass(SkuQuery.class);
        verify(spuDomain).skuVOList(queryCaptor.capture());
        assertEquals("MERCHANT-001", queryCaptor.getValue().getItemCode());
        assertEquals("MERCHANT-001", result.get(0).getItemCode());
    }
}
