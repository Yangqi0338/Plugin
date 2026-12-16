package com.newzkl.platform.plugin.scm.spi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.PalletGoodsService;
import com.newzkl.platform.plugin.scm.service.PlatformFreightTemplateService;
import com.newzkl.platform.plugin.scm.service.PlatformCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformGoodsStrategyTest {

    private final PlatformGoodsStrategy strategy = new PlatformGoodsStrategy();
    private final PlatformGateway gateway = mock(PlatformGateway.class);
    private final SpuRepository repository = mock(SpuRepository.class);
    private final SpuDomain spuDomain = mock(SpuDomain.class);

    @BeforeEach
    void setUp() {
        PalletGoodsService service = new PalletGoodsService();
        ReflectionTestUtils.setField(service, "platformGateway", gateway);
        ReflectionTestUtils.setField(service, "spuRepository", repository);
        ReflectionTestUtils.setField(strategy, "palletGoodsService", service);
        ReflectionTestUtils.setField(strategy, "platformGateway", gateway);
        ReflectionTestUtils.setField(strategy, "spuDomain", spuDomain);
        ReflectionTestUtils.setField(strategy, "apiConfig", new PlatformApiConfig());
    }

    @Test
    void selectionResolvesFreightFromPlatformInsteadOfSubmittedId() {
        var templates = mock(PlatformFreightTemplateService.class);
        ReflectionTestUtils.setField(strategy, "freightTemplates", templates);
        var detail = detail();
        detail.getSpu().setFreightTemplateId(999L);
        when(gateway.getSpuDetail(41L)).thenReturn(detail);
        when(templates.localId(detail.getSpu())).thenReturn(81L);
        var catalog = mock(PlatformCatalogService.class);
        ReflectionTestUtils.setField(strategy, "catalog", catalog);
        var local = new com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO();
        local.setOutSpuId("41");
        local.setFreightTemplateId(123L);
        strategy.bindLocalReferences(local);
        verify(catalog).bind(detail.getSpu(), local);
        assertEquals(81L, local.getFreightTemplateId());
    }

    @Test
    void pagesAndReadsOriginalIdsWithLocalLeTaiSelection() {
        PalletSpuQuery query = new PalletSpuQuery();
        query.setPageNo(2);
        query.setPageSize(25);
        query.setSpuName("茶");
        query.setSpuIdList(List.of(41L));
        query.setCategoryId(7L);
        query.setOutSpuId("41");
        Page<ApiSpuDetailVO> page = new Page<>();
        page.setRecords(List.of(detail()));
        when(gateway.getSupplierSpuPage(any())).thenReturn(page);
        when(gateway.getSpuDetail(41L)).thenReturn(detail());
        when(repository.spuId(SpuEnum.ChannelType.OUT, "41", LE_TAI)).thenReturn(9L);

        ApiSpuDetailVO listed = strategy.palletSpuPage(query).getRecords().getFirst();
        ArgumentCaptor<SpuPageReq> captor = ArgumentCaptor.forClass(SpuPageReq.class);
        verify(gateway).getSupplierSpuPage(captor.capture());
        SpuPageReq request = captor.getValue();
        assertEquals(2, request.getPageNo());
        assertEquals(25, request.getPageSize());
        assertEquals("茶", request.getName());
        assertEquals(List.of(41L), request.getSpuIdList());
        assertEquals(7L, request.getCategoryId());
        assertEquals("41", listed.getSpu().getOutSpuId());
        assertEquals(LE_TAI, listed.getSpu().getPlatformType());
        assertTrue(listed.getChoose());
        ApiSpuDetailVO found = strategy.palletSpu(query);
        assertTrue(found.getChoose());
        assertEquals("42", found.getSkuList().getFirst().getOutSkuId());
    }

    @Test
    void requiresExplicitSelectionSuccess() {
        when(gateway.selectSupplierSpus(any())).thenReturn(true, false, null);
        strategy.selectProduct("41");
        verify(gateway).selectSupplierSpus(argThat(req -> List.of("41").equals(req.getSpuIdList())));
        assertThrows(BusinessException.class, () -> strategy.selectProduct("41"));
        assertThrows(BusinessException.class, () -> strategy.selectProduct("41"));
    }

    @Test
    void refreshSnapshotUsesDirectPlatform() {
        when(gateway.getSpuDetail(41L)).thenReturn(detail());
        var snapshot = strategy.getProductById("41");
        assertEquals(LE_TAI, snapshot.getPlatformType());
        assertEquals("41", snapshot.getOutSpuId());
    }

    @Test
    void reportsSnapshotReadWithoutClaimingWriteSuccess() {
        when(gateway.getSpuDetail(41L)).thenReturn(detail());
        var result = strategy.sync(LE_TAI, "41", "{}");
        verify(spuDomain).syncThirdPartyGoods(argThat(snapshot -> snapshot.getPlatformType() == LE_TAI));
        assertEquals("{\"snapshotRead\":true}", result.getGoodsRes());
    }

    private ApiSpuDetailVO detail() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(41L);
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(42L);
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(spu);
        detail.setSkuList(List.of(sku));
        return detail;
    }
}
