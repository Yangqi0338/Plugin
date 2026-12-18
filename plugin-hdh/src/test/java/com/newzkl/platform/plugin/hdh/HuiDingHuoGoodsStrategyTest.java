package com.newzkl.platform.plugin.hdh;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum.OutState;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoProductBatchRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoProductDetailRes;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsUtils;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HuiDingHuoGoodsStrategyTest {

    private final ThirdPartyGoodsDomain goodsDomain = mock(ThirdPartyGoodsDomain.class);
    private final PalletGoodsService palletGoodsService = mock(PalletGoodsService.class);
    private final ThirdPartyGoodsStrategy strategy = new HuiDingHuoGoodsStrategy(
            goodsDomain, mock(SpuDomain.class), palletGoodsService);

    @Test
    void excludesPlatformGoodsFromHdhPageAndDetail() {
        PalletGoodsService service = new PalletGoodsService();
        PalletSpuQuery query = new PalletSpuQuery();
        query.setSpuChannelSource(SpuEnum.SpuChannelSource.PLATFORM);
        assertTrue(service.palletSpuPage(query).getRecords().isEmpty());
        assertNull(service.palletSpuDetail(query));
    }

    @Test
    void delegatesPalletReadsAndDoesNotRequireRemoteSelection() {
        PalletSpuQuery query = new PalletSpuQuery();
        PalletCategoryQuery category = new PalletCategoryQuery();
        strategy.palletSpuPage(query);
        strategy.palletSpu(query);
        strategy.palletCategoryList(category);
        strategy.selectProduct("hdh-1");
        verify(palletGoodsService).palletSpuPage(query);
        verify(palletGoodsService).palletSpuDetail(query);
        verify(palletGoodsService).palletCategoryList(category);
    }

    @Test
    void queriesHdhWithoutLegacyChannelAndChecksLocalSelectionByPlatform() {
        SpuRepository repository = mock(SpuRepository.class);
        when(repository.spuId(SpuEnum.ChannelType.OUT, "41", PlatformTypeEnum.HUI_DING_HUO)).thenReturn(1L);
        PalletGoodsService service = new PalletGoodsService();
        ReflectionTestUtils.setField(service, "spuRepository", repository);
        HuiDingHuoProductBatchRes.Item item = new HuiDingHuoProductBatchRes.Item();
        item.setId("41");
        item.setRichDesc("");
        item.setImageList(List.of());
        item.setSellingPoints(List.of());
        HuiDingHuoProductBatchRes.DataDTO data = new HuiDingHuoProductBatchRes.DataDTO();
        data.setTotal(1);
        data.setItemList(List.of(item));
        HuiDingHuoProductBatchRes response = new HuiDingHuoProductBatchRes();
        response.setSuccess(1);
        response.setData(data);
        try (MockedStatic<HuiDingHuoApiUtils> api = mockStatic(HuiDingHuoApiUtils.class)) {
            api.when(() -> HuiDingHuoApiUtils.batchGetProducts(any())).thenReturn(response);
            PalletSpuQuery query = new PalletSpuQuery();
            query.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
            var page = service.palletSpuPage(query);
            assertEquals(10, page.getSize());
            var spu = page.getRecords().getFirst();
            assertEquals(PlatformTypeEnum.HUI_DING_HUO, spu.getPlatformType());
            assertTrue(spu.getChoose());
        }
    }

    @Test
    void routesProductQueryAndCallbackThroughSameHdhStrategy() {
        assertTrue(strategy.supports(PlatformTypeEnum.HUI_DING_HUO));
        assertFalse(strategy.supports(PlatformTypeEnum.LE_TAI));

        HuiDingHuoProductDetailRes.Item item = new HuiDingHuoProductDetailRes.Item();
        item.setId("hdh-1");
        item.setShelfStatus(1);
        item.setIsDelete(0);
        HuiDingHuoProductDetailRes response = new HuiDingHuoProductDetailRes();
        response.setData(List.of(item));
        when(goodsDomain.syncSpuOutState("hdh-1", OutState.ON_SHELF, PlatformTypeEnum.HUI_DING_HUO)).thenReturn(42L);

        try (MockedStatic<HuiDingHuoGoodsUtils> api = mockStatic(HuiDingHuoGoodsUtils.class)) {
            api.when(() -> HuiDingHuoGoodsUtils.getProductById(argThat(req -> List.of("hdh-1").equals(req.getIds()))))
                    .thenReturn(response);
            ThirdPartyGoodsSnapshotDTO snapshot = strategy.getProductById("hdh-1");
            assertNotNull(snapshot);
            assertEquals("hdh-1", snapshot.getOutSpuId());
            assertEquals(PlatformTypeEnum.HUI_DING_HUO, snapshot.getPlatformType());
            assertEquals(OutState.ON_SHELF, snapshot.getOutState());

            ThirdPartyGoodsResult result = strategy.sync(PlatformTypeEnum.HUI_DING_HUO, snapshot.getOutSpuId(),
                    JSONUtil.toJsonStr(item));
            verify(goodsDomain).syncSpuOutState("hdh-1", OutState.ON_SHELF, PlatformTypeEnum.HUI_DING_HUO);
            assertEquals("hdh-1", result.getOutSpuId());
            assertTrue(JSONUtil.parseObj(result.getGoodsRes()).getBool("synced"));
        }
    }

    @Test
    void returnsNullSnapshotAndEmptyListsWhenHdhReturnsNoResponse() {
        try (MockedStatic<HuiDingHuoGoodsUtils> api = mockStatic(HuiDingHuoGoodsUtils.class)) {
            assertNull(strategy.getProductById("missing"));
            assertTrue(strategy.getCategoryList().isEmpty());
            assertTrue(strategy.getBrandList(1, 10).isEmpty());
            assertTrue(strategy.getBrands(List.of("brand-1")).isEmpty());
            assertTrue(strategy.getChannelTypeList().isEmpty());
            assertTrue(strategy.getAreaAddressList().isEmpty());
        }
    }
}
