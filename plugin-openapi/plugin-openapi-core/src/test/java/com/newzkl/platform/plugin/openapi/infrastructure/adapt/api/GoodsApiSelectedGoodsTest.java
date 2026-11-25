package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsApiSelectedGoodsTest {

    private final StoreGoodsFacade stores = mock(StoreGoodsFacade.class);
    private final SpuDomain spus = mock(SpuDomain.class);
    private final SpuService details = mock(SpuService.class);
    private final GoodsApiImpl goods = new GoodsApiImpl(details, spus, null, null, null, stores, null, null);

    @Test
    void listAndDetailUseSelectedIdsAndEachSelectedSkuPrice() {
        SpuVO spu = new SpuVO();
        spu.setId(10L);
        spu.setState(SpuEnum.State.SALE);
        spu.setOutSpuId("upstream-product");
        SkuVO sku = new SkuVO();
        sku.setId(20L);
        sku.setSpuId(10L);
        sku.setSupplyPrice(Money.of(200));
        sku.setOutSkuId("upstream-sku");
        SkuVO secondSku = new SkuVO();
        secondSku.setId(21L);
        secondSku.setSpuId(10L);
        StoreGoodsDetailRpcVO selected = new StoreGoodsDetailRpcVO();
        selected.setId(100L);
        selected.setSpuId(10L);
        selected.setState(StoreGoodsEnum.State.UNLISTED);
        selected.setUnitPrice(Money.of(500));
        StoreGoodsDetailRpcVO skuRow = new StoreGoodsDetailRpcVO();
        skuRow.setId(200L);
        skuRow.setGoodsId(100L);
        skuRow.setSkuId(20L);
        skuRow.setSupplierPrice(Money.of(300));
        StoreGoodsDetailRpcVO secondRow = new StoreGoodsDetailRpcVO();
        secondRow.setId(201L);
        secondRow.setGoodsId(100L);
        secondRow.setSkuId(21L);
        secondRow.setSupplierPrice(Money.of(400));
        Page<StoreGoodsDetailRpcVO> selectedPage = new Page<>(2, 5, 6);
        selectedPage.setRecords(List.of(selected));
        when(stores.pageChannelSelectedSpu(any())).thenReturn(selectedPage);
        when(stores.listSkuBySelectedSpuIds(StoreGoodsIdsRpcQuery.of(42L, List.of(100L))))
                .thenReturn(List.of(skuRow, secondRow));
        when(spus.listSelect(any())).thenReturn(List.of(spu));
        when(spus.skuVOList(any())).thenReturn(List.of(secondSku, sku));

        var page = goods.selectList(42L, new SelectListApiReq());
        assertEquals(6, page.getTotal());
        assertEquals(2, page.getCurrent());
        ApiSpuDetailVO detail = page.getRecords().getFirst().detail();
        assertEquals(100L, detail.getSpu().getId());
        assertEquals(SpuEnum.State.DOWN, detail.getSpu().getState());
        assertEquals(Money.of(500), detail.getSpu().getUnitPrice());
        assertNull(detail.getSpu().getOutSpuId());
        assertEquals(200L, detail.getSkuList().getFirst().getId());
        assertEquals(100L, detail.getSkuList().getFirst().getSpuId());
        assertEquals(Money.of(300), detail.getSkuList().getFirst().getSupplyPrice());
        assertNull(detail.getSkuList().getFirst().getOutSkuId());
        assertEquals(201L, detail.getSkuList().getLast().getId());
        assertEquals(Money.of(400), detail.getSkuList().getLast().getSupplyPrice());
        assertEquals(detail, goods.selectDetail(42L, 100L).detail());
        ArgumentCaptor<ChannelSelectedSpuRpcQuery> query = ArgumentCaptor.forClass(ChannelSelectedSpuRpcQuery.class);
        verify(stores, times(2)).pageChannelSelectedSpu(query.capture());
        assertEquals(42L, query.getValue().getChannelId());
        assertEquals(List.of(100L), query.getValue().getIdList());
    }

    @Test
    void directSpuDetailUsesOriginalIdsAndPrices() {
        when(stores.queryChannelExistGoodsIds(ChannelGoodsRpcQuery.of(42L, List.of(10L))))
                .thenReturn(List.of(10L));
        SpuVO spu = new SpuVO();
        spu.setId(10L);
        SkuVO sku = new SkuVO();
        sku.setId(20L);
        sku.setSpuId(10L);
        sku.setSupplyPrice(Money.of(200));
        spu.setSkuList(List.of(sku));
        when(details.spuVO(10L, false)).thenReturn(spu);

        ApiSpuDetailVO detail = goods.spuDetail(42L, 10L);
        assertEquals(10L, detail.getSpu().getId());
        assertEquals(20L, detail.getSkuList().getFirst().getId());
        assertEquals(10L, detail.getSkuList().getFirst().getSpuId());
        assertEquals(Money.of(200), detail.getSkuList().getFirst().getSupplyPrice());
        assertThrows(BusinessException.class, () -> goods.spuDetail(42L, 100L));
    }

    @Test
    void selectedDetailRejectsIdsOutsideTheChannelSpuQuery() {
        when(stores.pageChannelSelectedSpu(any())).thenReturn(new Page<>());
        assertThrows(BusinessException.class, () -> goods.selectDetail(42L, 100L));
        verifyNoInteractions(spus, details);
    }
}
