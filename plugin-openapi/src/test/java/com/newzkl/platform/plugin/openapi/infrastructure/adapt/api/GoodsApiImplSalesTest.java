package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 开放平台 SPU 出参销量回归测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class GoodsApiImplSalesTest {

    @Mock
    private SpuService spuService;

    @Mock
    private SpuDomain spuDomain;

    @InjectMocks
    private GoodsApiImpl goodsApi;

    @Test
    @DisplayName("开放平台 spuList: sellNum 只取真实销量")
    void spuList_shouldReturnRealSellNum() {
        SpuVO vo = new SpuVO();
        vo.setId(1L);
        vo.setSellNum(7);
        vo.getExpand().setVirtualSaleNum(5);
        when(spuDomain.listSelect(any())).thenReturn(List.of(vo));

        ApiSpuVO res = goodsApi.spuList(1L, List.of(1L)).get(0);

        assertEquals(7, res.getSellNum());
    }

    @Test
    @DisplayName("开放平台 spuDetail: sellNum 只取真实销量")
    void spuDetail_shouldReturnRealSellNum() {
        SpuVO vo = new SpuVO();
        vo.setId(1L);
        vo.setSellNum(7);
        vo.getExpand().setVirtualSaleNum(5);
        vo.setSkuList(List.of());
        when(spuService.spuVO(1L, false)).thenReturn(vo);

        ApiSpuVO res = goodsApi.spuDetail(1L, 1L).getSpu();

        assertEquals(7, res.getSellNum());
    }
}
