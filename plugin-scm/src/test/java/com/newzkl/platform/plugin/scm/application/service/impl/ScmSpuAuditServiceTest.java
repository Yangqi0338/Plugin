package com.newzkl.platform.plugin.scm.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.scm.config.PlatformApiConfig;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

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
    private final SpuAuditServiceImpl service = new SpuAuditServiceImpl(gateway, repository, domain, new PlatformApiConfig());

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
    void retryAfterRemoteSuccessOnlyRebuildsMissingLocalProduct() {
        when(gateway.getSupplierPendingSpuPage(any())).thenReturn(new Page<>());
        ApiSpuDetailVO selected = detail();
        selected.setChoose(true);
        when(gateway.getSpuDetail(SPU)).thenReturn(selected);
        when(repository.spuId(SpuEnum.ChannelType.OUT, SPU.toString(), PlatformTypeEnum.LE_TAI)).thenReturn(null, 71L);
        when(domain.spuPreSave(any())).thenReturn(71L);
        when(repository.spuAuditStateEdit(any(), any(), eq(true))).thenReturn(1);

        service.approveSupplierSpu(SPU, null, PRICES);
        service.approveSupplierSpu(SPU, null, PRICES);

        verify(gateway, never()).approveSupplierSpu(any(), any(), any());
        verify(gateway, never()).createZeroProfitStoreGoods(any(), any());
        verify(domain).spuPreSave(any());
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
