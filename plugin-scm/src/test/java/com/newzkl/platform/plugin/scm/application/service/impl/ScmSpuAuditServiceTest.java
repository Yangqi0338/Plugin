package com.newzkl.platform.plugin.scm.application.service.impl;

import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonDeserializer;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.PlatformFreightTemplateService;
import com.newzkl.platform.plugin.scm.service.PlatformCatalogService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * SCM 供应商初审与单边成功后的补建。
 *
 * @author KC
 */
class ScmSpuAuditServiceTest {

    private static final Long SPU = 9007199254740993L;
    private static final Long SKU = 9007199254740995L;
    private static final Long SUPPLIER = 37L;
    private static final Map<Long, String> PRICES = Map.of(SKU, "16.00");
    private final PlatformGateway gateway = mock(PlatformGateway.class);
    private final SpuRepository repository = mock(SpuRepository.class);
    private final SpuDomain domain = mock(SpuDomain.class);
    private final PlatformFreightTemplateService freightTemplates = mock(PlatformFreightTemplateService.class);
    private final SpuAuditServiceImpl service = new SpuAuditServiceImpl(gateway, repository, domain,
            new PlatformApiConfig(), freightTemplates, mock(PlatformCatalogService.class));

    @Test
    void pendingHttpSnapshotPreservesSupplierTimesAndDistinctPricesInListAndDetail() {
        PlatformGateway remote = new PlatformGateway();
        PlatformApiConfig config = new PlatformApiConfig();
        config.setBaseUrl("https://platform.invalid");
        config.setAppId("test-app");
        config.setAppSecret("test-secret");
        ReflectionTestUtils.setField(remote, "apiConfig", config);
        ReflectionTestUtils.setField(remote, "objectMapper", new ObjectMapper().findAndRegisterModules()
                .registerModule(new SimpleModule().addDeserializer(Money.class, new MoneyJsonDeserializer())));
        String url = config.getBaseUrl() + "/api/v1/spus/supplier/pending/page";
        var outbound = spy(HttpUtil.createPost(url));
        HttpResponse response = mock(HttpResponse.class);
        when(response.isOk()).thenReturn(true);
        when(response.body()).thenReturn("""
                {"success":true,"data":{"total":1,"records":[{"spu":{
                  "id":11,"accountId":37,"accountName":"供应商甲","industryName":"食品",
                  "createTime":"2026-11-01T10:00:00","updateTime":"2026-11-02T10:00:00",
                  "marketPrice":"31","marketPriceBegan":"31","marketPriceEnd":"39",
                  "salePrice":"20","salePriceBegan":"20","salePriceEnd":"23",
                  "supplierPriceBegan":"18","supplierPriceEnd":"19"},
                  "skuList":[{"id":12,"spuId":11,"marketPrice":"39","salePrice":"23"}]}]}}
                """);
        doReturn(response).when(outbound).execute();
        try (var http = mockStatic(HttpUtil.class)) {
            http.when(() -> HttpUtil.createPost(url)).thenReturn(outbound);
            var audit = new SpuAuditServiceImpl(remote, repository, domain, config, freightTemplates, mock(PlatformCatalogService.class));
            var row = audit.pendingPage(new SpuQuery()).getRecords().getFirst();
            var detail = audit.pendingDetail(11L);
            assertEquals(LocalDateTime.of(2026, 11, 1, 10, 0), row.getCreateTime());
            assertEquals(row.getCreateTime().plusDays(1), row.getUpdateTime());
            assertEquals(row.getCreateTime(), detail.getCreateTime());
            assertEquals(row.getUpdateTime(), detail.getUpdateTime());
            assertEquals(Money.of("31"), row.getMarketPrice());
            assertEquals(Money.of("20"), row.getSalePrice());
            assertEquals(Money.of("18"), row.getSupplyPrice());
            assertEquals(row.getMarketPrice(), detail.getMarketPrice());
            assertEquals(row.getSalePrice(), detail.getSalePrice());
            assertEquals(row.getSupplyPrice(), detail.getSupplyPrice());
            for (var expand : List.of(row.getExpand(), detail.getExpand())) {
                assertEquals("供应商甲", expand.getAccountName());
                assertEquals(Money.of("31"), expand.getMarketPriceBegan());
                assertEquals(Money.of("39"), expand.getMarketPriceEnd());
                assertEquals(Money.of("20"), expand.getSalePriceBegan());
                assertEquals(Money.of("23"), expand.getSalePriceEnd());
                assertEquals(Money.of("18"), expand.getSupplierPriceBegan());
                assertEquals(Money.of("19"), expand.getSupplierPriceEnd());
            }
            var mapper = new ObjectMapper().findAndRegisterModules();
            for (var result : List.of(row, detail)) {
                var output = mapper.valueToTree(result);
                assertEquals("食品", output.path("industryName").asText());
                assertEquals("供应商甲", output.path("accountName").asText());
                assertEquals(mapper.valueToTree(Money.of("39")), output.path("marketPriceEnd"));
                assertEquals(mapper.valueToTree(Money.of("23")), output.path("salePriceEnd"));
            }
            assertEquals(Money.of("39"), detail.getSkuList().getFirst().getMarketPrice());
            assertEquals(Money.of("23"), detail.getSkuList().getFirst().getSalePrice());
        }
    }

    @Test
    void pagePreservesFiltersAndOriginalIds() {
        SpuQuery query = new SpuQuery();
        query.setPageNo(2);
        query.setPageSize(5);
        query.setName("苹果");
        query.setCategoryId(7L);
        query.setIdList(List.of(SPU));
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(detail()));

        var result = service.pendingPage(query);

        verify(gateway).getSupplierPendingSpuPage(argThat(req -> req.getPageNo() == 2 && req.getPageSize() == 5
                && req.getCategoryId() == 7L && "苹果".equals(req.getName()) && req.getSpuIdList().equals(List.of(SPU))));
        assertEquals(2, result.getCurrent());
        assertEquals(5, result.getSize());
        assertEquals(8, result.getTotal());
        assertEquals(SPU, result.getRecords().getFirst().getId());
        assertEquals(AuditEnum.State.AUDITING, result.getRecords().getFirst().getAuditState());
    }

    @Test
    void detailPreservesSkuKeysForPriceEditing() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(detail()));
        var result = service.pendingDetail(SPU);
        verify(gateway).getSupplierPendingSpuPage(argThat(req -> List.of(SPU).equals(req.getSpuIdList())));
        assertEquals(SPU, result.getId());
        assertEquals(SKU, result.getSkuList().getFirst().getId());
        assertEquals(AuditEnum.State.AUDITING, result.getAuditState());
        assertEquals(PlatformTypeEnum.LE_TAI, result.getPlatformType());
    }

    @Test
    void approveImportsPostAuditPricesAndNeverReusesUpstreamKeysAsLocalKeys() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(detail()));
        when(gateway.approveSupplierSpu(SUPPLIER, SPU, PRICES)).thenReturn(true);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null);
        ApiSpuDetailVO approved = detail();
        approved.getSpu().setFreightTemplateId(999L);
        when(freightTemplates.localId(approved.getSpu())).thenReturn(81L);
        approved.getSkuList().getFirst().setSalePrice(Money.of("16.00"));
        when(gateway.getSpuDetail(SPU)).thenReturn(approved);
        prepareImport();

        service.approveSupplierSpu(SPU, null, PRICES);

        var order = inOrder(gateway, domain);
        order.verify(gateway).approveSupplierSpu(SUPPLIER, SPU, PRICES);
        order.verify(gateway).getSpuDetail(SPU);
        order.verify(gateway).createZeroProfitStoreGoods(SUPPLIER, SPU);
        var captured = ArgumentCaptor.forClass(SpuDTO.class);
        order.verify(domain).spuPreSave(captured.capture());
        SpuDTO local = captured.getValue();
        assertNull(local.getId());
        assertEquals(81L, local.getFreightTemplateId());
        assertEquals(SpuEnum.ChannelType.OUT, local.getChannelType());
        assertEquals(PlatformTypeEnum.LE_TAI, local.getPlatformType());
        assertEquals(SPU.toString(), local.getOutSpuId());
        var sku = local.getSkuList().getFirst();
        assertNull(sku.getId());
        assertNull(sku.getSpuId());
        assertEquals(SKU.toString(), sku.getOutSkuId());
        assertEquals(1600L, sku.getSalePrice().getCent());
        verify(repository).spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI);
        verify(repository).spuAuditStateEdit(argThat(update -> update.getId() == 71L
                && update.getAuditState() == AuditEnum.State.SUCCESS), eq(List.of(AuditEnum.State.CUSTOM)), eq(true));
    }

    @Test
    void approvedOnShelfSpuIsImmediatelySaleableWithoutWaitingForNotification() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(detail()));
        when(gateway.approveSupplierSpu(SUPPLIER, SPU, PRICES)).thenReturn(true);
        ApiSpuDetailVO approved = detail();
        approved.getSpu().setSaleState(CommonEnum.YesOrNo.YES);
        when(gateway.getSpuDetail(SPU)).thenReturn(approved);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null);
        prepareImport();

        service.approveSupplierSpu(SPU, null, PRICES);

        verify(domain).spuPreSave(argThat(local -> local.getOutState() == PalletGoodsEnum.OutState.ON_SHELF));
        verify(repository).spuAuditStateEdit(argThat(update -> update.getId() == 71L
                && update.getState() == SpuEnum.State.SALE && update.getAuditState() == AuditEnum.State.SUCCESS),
                eq(List.of(AuditEnum.State.CUSTOM)), eq(true));
        verify(repository).markFirstListTime(List.of(71L));
    }

    @Test
    void retryAfterRemoteSuccessOnlyRebuildsMissingLocalProduct() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(new Page<>());
        ApiSpuDetailVO selected = detail();
        selected.setChoose(true);
        selected.getSpu().setSaleState(CommonEnum.YesOrNo.NO);
        when(gateway.getSpuDetail(SPU)).thenReturn(selected);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null, 71L);
        when(domain.spuPreSave(any())).thenReturn(71L);
        when(repository.spuAuditStateEdit(any(), any(), eq(true))).thenReturn(1);

        service.approveSupplierSpu(SPU, null, PRICES);
        service.approveSupplierSpu(SPU, null, PRICES);

        verify(gateway, never()).approveSupplierSpu(any(), any(), any());
        verify(gateway, never()).createZeroProfitStoreGoods(any(), any());
        verify(domain).spuPreSave(any());
        verify(repository).spuAuditStateEdit(argThat(update -> update.getState() == SpuEnum.State.DOWN),
                eq(List.of(AuditEnum.State.CUSTOM)), eq(true));
        verify(repository, never()).markFirstListTime(any());
    }

    @Test
    void existingLocalProductOnlyNeedsMissingPlatformRelation() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(new Page<>());
        ApiSpuDetailVO approved = detail();
        approved.setChoose(false);
        when(gateway.getSpuDetail(SPU)).thenReturn(approved);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(71L);
        when(gateway.createZeroProfitStoreGoods(SUPPLIER, SPU)).thenReturn(true);

        service.approveSupplierSpu(SPU, null, PRICES);

        verify(gateway).createZeroProfitStoreGoods(SUPPLIER, SPU);
        verifyNoInteractions(domain);
    }

    @Test
    void authorizedProductCannotBeRebuiltAsOwned() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(new Page<>());
        ApiSpuDetailVO other = detail();
        other.getSpu().setAuthorized(true);
        when(gateway.getSpuDetail(SPU)).thenReturn(other);
        assertThrows(BusinessException.class, () -> service.approveSupplierSpu(SPU, null, PRICES));
        verify(gateway, never()).createZeroProfitStoreGoods(any(), any());
        verifyNoInteractions(domain);
    }

    @Test
    void failedApprovalOrProcurementCannotCreateLocalProduct() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(detail()));
        when(gateway.approveSupplierSpu(SUPPLIER, SPU, PRICES)).thenReturn(false, true);
        assertThrows(BusinessException.class, () -> service.approveSupplierSpu(SPU, null, PRICES));
        verify(gateway, never()).getSpuDetail(any());
        when(gateway.getSpuDetail(SPU)).thenReturn(detail());
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null);
        when(gateway.createZeroProfitStoreGoods(SUPPLIER, SPU)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.approveSupplierSpu(SPU, null, PRICES));
        verifyNoInteractions(domain);
    }

    @Test
    void refuseRequiresExactPendingIdAndSupplierAndOnlyWritesToPlatform() {
        ApiSpuDetailVO wrong = detail();
        wrong.getSpu().setId(33L);
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(wrong), page(detail()));
        assertThrows(BusinessException.class, () -> service.rejectSupplierSpu(SPU, null, "原因"));
        assertThrows(BusinessException.class, () -> service.rejectSupplierSpu(SPU, 44L, "原因"));
        when(gateway.rejectSupplierSpu(SUPPLIER, SPU, "原因")).thenReturn(false, true);
        assertThrows(BusinessException.class, () -> service.rejectSupplierSpu(SPU, null, "原因"));
        service.rejectSupplierSpu(SPU, null, "原因");
        verify(gateway, times(2)).rejectSupplierSpu(SUPPLIER, SPU, "原因");
        verifyNoInteractions(repository, domain);
    }

    @Test
    void invalidSkuSnapshotCannotBeUsedForPricingOrImport() {
        ApiSpuDetailVO malformed = detail();
        malformed.getSkuList().getFirst().setSpuId(33L);
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(page(malformed), new Page<>());
        assertThrows(BusinessException.class, () -> service.pendingDetail(SPU));
        when(gateway.getSpuDetail(SPU)).thenReturn(malformed);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.approveSupplierSpu(SPU, null, PRICES));
        verify(gateway, never()).createZeroProfitStoreGoods(any(), any());
        verifyNoInteractions(domain);
    }

    @Test
    void missingPendingResponseMustNotBeTreatedAsAnApprovedProduct() {
        assertThrows(BusinessException.class, () -> service.approveSupplierSpu(SPU, null, PRICES));
        verify(gateway, never()).getSpuDetail(any());
        verifyNoInteractions(domain);
    }

    @Test
    void cancellationRejectsOwnedButAllowsAuthorizedAndUnrelatedProducts() {
        SpuDTO local = new SpuDTO();
        local.setChannelType(SpuEnum.ChannelType.OUT);
        local.setOutSpuId(SPU.toString());
        when(repository.detail(71L)).thenReturn(local);
        service.checkCancelable(71L);
        verifyNoInteractions(gateway);
        local.setPlatformType(PlatformTypeEnum.LE_TAI);
        ApiSpuDetailVO remote = detail();
        when(gateway.getSpuDetail(SPU)).thenReturn(remote);
        assertThrows(BusinessException.class, () -> service.checkCancelable(71L));
        remote.getSpu().setAuthorized(true);
        service.checkCancelable(71L);
    }

    private void prepareImport() {
        when(gateway.createZeroProfitStoreGoods(SUPPLIER, SPU)).thenReturn(true);
        when(domain.spuPreSave(any())).thenReturn(71L);
        when(repository.spuAuditStateEdit(any(), any(), eq(true))).thenReturn(1);
    }

    private Page<ApiSpuDetailVO> page(ApiSpuDetailVO detail) {
        return new Page<ApiSpuDetailVO>(2, 5, 8).setRecords(List.of(detail));
    }

    private ApiSpuDetailVO detail() {
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(SPU);
        spu.setAccountId(SUPPLIER);
        spu.setOutSpuId("P的上游商品号");
        ApiSkuVO sku = new ApiSkuVO();
        sku.setId(SKU);
        sku.setSpuId(SPU);
        sku.setOutSkuId("P的上游规格号");
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(spu);
        detail.setSkuList(List.of(sku));
        return detail;
    }
}
