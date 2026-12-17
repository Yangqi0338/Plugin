package com.newzkl.platform.plugin.platform.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLockAspect;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuEditReq;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.base.biz.supplier.domain.SupplierDomain;
import com.newzkl.platform.base.biz.supplier.model.dto.SupplierDTO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlatformOpenapiSpuServiceTest {
    private final PlatformSupplierDAO suppliers = mock(PlatformSupplierDAO.class);
    private final PlatformSpuDAO spus = mock(PlatformSpuDAO.class);
    private final SpuService goods = mock(SpuService.class);
    private final SpuDomain domain = mock(SpuDomain.class);
    private final StoreGoodsFacade store = mock(StoreGoodsFacade.class);
    private final AccountConfigFacade finance = mock(AccountConfigFacade.class);
    private final PlatformSpuAuditService audit = mock(PlatformSpuAuditService.class);
    private final TenantChannelPolicy tenants = mock(TenantChannelPolicy.class);
    private final SupplierDomain supplierDomain = mock(SupplierDomain.class);
    private final PlatformOpenapiSpuService service = new PlatformOpenapiSpuService(
            suppliers, domain, goods, spus, store, finance, audit, tenants, supplierDomain);

    @BeforeEach
    void bindTenant() {
        when(tenants.isTenantChannel(7L)).thenReturn(true);
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void unboundChannelCannotReadPendingOrSelectableGoodsOrSelect() {
        TenantContext.set(99L);
        when(tenants.isTenantChannel(7L)).thenReturn(false);
        SpuSelectReq selection = new SpuSelectReq();
        selection.setSpuIdList(List.of("20"));
        assertThrows(BusinessException.class, () -> service.supplierPendingPage(7L, new SpuPageReq()));
        assertThrows(BusinessException.class, () -> service.supplierPage(7L, new SpuPageReq()));
        assertThrows(BusinessException.class, () -> service.select(7L, selection));
        verifyNoInteractions(suppliers, finance, domain, spus, store);
        assertEquals(99L, TenantContext.get());
        assertFalse(TenantContext.isIgnore());
    }

    @Test
    void emptySupplierScopeDoesNotQueryAllPendingGoods() {
        TenantContext.set(99L);
        when(suppliers.selectIdsByChannelId(7L)).thenAnswer(invocation -> {
            assertTrue(TenantContext.isIgnore());
            assertNull(TenantContext.get());
            return List.of();
        });
        assertEquals(0, service.supplierPendingPage(7L, new SpuPageReq()).getTotal());
        verify(suppliers).selectIdsByChannelId(7L);
        verifyNoInteractions(domain);
        assertEquals(99L, TenantContext.get());
        assertFalse(TenantContext.isIgnore());
    }

    @Test
    void editRejectsAnotherSuppliersSpuAndRestoresContext() {
        TenantContext.set(99L);
        TenantContext.setIgnore(true);
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO other = new PlatformSpuDO();
        other.setAccountId(11L);
        when(spus.selectById(20L)).thenReturn(other);
        SupplierSpuEditReq request = new SupplierSpuEditReq();
        request.setSupplierId(10L);
        request.setSpuId(20L);
        request.setSpu(new SpuDTO());
        assertThrows(BusinessException.class, () -> service.syncSupplierSpuEdit(7L, request));
        verify(spus).selectById(20L);
        verifyNoInteractions(domain, store);
        assertEquals(99L, TenantContext.get());
        assertTrue(TenantContext.isIgnore());
    }

    @Test
    void foreignSupplierCannotCreateStoreGoods() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(11L));
        assertThrows(BusinessException.class, () -> service.createZeroProfitStoreGoods(7L, 10L, 20L));
        verifyNoInteractions(spus, store);
    }

    @Test
    void missingOrInternalScopeCannotListSelectOrOrderEvenOwnedGoods() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of("20"));
        when(domain.skuVOList(any())).thenReturn(List.of(sku(1L, 20L)));
        assertThrows(BusinessException.class, () -> service.supplierPage(7L, new SpuPageReq()));
        assertThrows(BusinessException.class, () -> service.select(7L, request));
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        for (var scope : new ChannelEnum.PalletScope[]{null, ChannelEnum.PalletScope.ALL_PLATFORM,
                ChannelEnum.PalletScope.BIND_MARKET}) {
            configureScope(scope);
            assertThrows(BusinessException.class, () -> service.supplierPage(7L, new SpuPageReq()));
            assertThrows(BusinessException.class, () -> service.select(7L, request));
            assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        }
        verifyNoInteractions(spus, store);
    }

    @Test
    void allMarketRequiresExclusiveBindingForPageVouchersAndOrdersEvenWithoutOwnedSuppliers() {
        PlatformSpuAuditServiceTest.initTableInfo();
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of());
        configureScope(ChannelEnum.PalletScope.BIND_ALL_MARKET);
        when(spus.selectPage(any(), any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<PlatformSpuDO> wrapper = invocation.getArgument(1);
            String sql = wrapper.getSqlSegment();
            assertTrue(sql.contains("c.target_id = #{"));
            assertTrue(sql.contains("g.target_id = spu.id"));
            assertTrue(sql.contains("m.market_type ="));
            assertFalse(sql.contains("platform_audit_state"));
            assertTrue(wrapper.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.YES));
            assertTrue(sql.contains("platform_sale_price >"));
            assertTrue(sql.contains("platform_audit_flag ="));
            assertFalse(wrapper.getParamNameValuePairs().containsValue("GENERAL"));
            assertTrue(wrapper.getParamNameValuePairs().containsValue("AUTHORIZED"));
            assertTrue(wrapper.getParamNameValuePairs().containsValue("EXCLUSIVE"));
            assertTrue(sql.contains("ec.target_id = #{"), sql);
            assertTrue(sql.contains("em.del_flag = 0"), sql);
            assertTrue(sql.contains("em.market_type = #{"), sql);
            assertTrue(wrapper.getParamNameValuePairs().containsValue(7L));
            assertFalse(sql.contains("tenant_id"));
            return new Page<PlatformSpuDO>();
        });
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of("20"));
        assertTrue(service.supplierPage(7L, new SpuPageReq()).getRecords().isEmpty());
        assertThrows(BusinessException.class, () -> service.select(7L, request));
        when(domain.skuVOList(any())).thenReturn(List.of(sku(1L, 20L)));
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        verify(spus, times(3)).selectPage(any(), any());
        verifyNoInteractions(store);
    }

    @Test
    void approvedSupplierCanCreateStoreGoodsOnlyForItsChannel() {
        configureScope(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO owned = new PlatformSpuDO();
        owned.setAccountId(10L);
        owned.setAuditState(AuditEnum.State.SUCCESS);
        when(spus.selectById(20L)).thenReturn(owned);
        PlatformSpuAuditServiceTest.initTableInfo();
        owned.setId(20L);
        when(spus.selectPage(any(), any())).thenReturn(new Page<PlatformSpuDO>().setRecords(List.of(owned)));
        assertTrue(service.createZeroProfitStoreGoods(7L, 10L, 20L));
        verify(store).createZeroProfitStoreGoods(argThat(req -> Long.valueOf(7L).equals(req.getChannelId())
                && Long.valueOf(20L).equals(req.getSpuId())));
    }

    @Test
    void exclusiveScopeWithoutSuppliersIsEmpty() {
        configureScope(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
        PlatformSpuAuditServiceTest.initTableInfo();
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of());
        assertEquals(0, service.supplierPage(7L, new SpuPageReq()).getTotal());
        verifyNoInteractions(spus);
    }

    @Test
    void exclusiveScopeOnlyIncludesOwnedApprovedSpusAndRequestedIds() {
        PlatformSpuAuditServiceTest.initTableInfo();
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        configureScope(ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET);
        when(spus.selectPage(any(), any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<PlatformSpuDO> query = invocation.getArgument(1);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("account_id IN"));
            assertTrue(sql.contains(" id IN"));
            assertTrue(sql.contains("market_relation"));
            assertTrue(sql.contains("g.target_id = spu.id"));
            assertTrue(query.getParamNameValuePairs().values().containsAll(List.of("EXCLUSIVE", 7L)));
            assertFalse(query.getParamNameValuePairs().containsValue("AUTHORIZED"));
            assertFalse(sql.contains("platform_audit"));
            assertTrue(query.getParamNameValuePairs().values().containsAll(List.of(20L, 10L, AuditEnum.State.SUCCESS)));
            return new Page<PlatformSpuDO>();
        });
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(20L));
        service.supplierPage(7L, request);
        verify(spus).selectPage(any(), any());
        verify(finance).queryChannelConfig(argThat(q -> q.getChannelId().equals(7L)));
    }

    @Test
    void pendingPageCarriesSupplierTimesAndIndependentPriceRanges() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        SpuVO source = product(20L);
        source.setCreateTime(LocalDateTime.of(2026, 11, 1, 10, 0));
        source.setUpdateTime(source.getCreateTime().plusDays(1));
        source.setAccountId(10L);
        var supplier = new SupplierDTO();
        supplier.setId(10L);
        supplier.setIndustryName("食品");
        when(supplierDomain.listByIds(List.of(10L))).thenReturn(List.of(supplier));
        source.getExpand().setAccountName("供应商甲");
        source.getExpand().setMarketPriceBegan(Money.of(3100));
        source.getExpand().setMarketPriceEnd(Money.of(3900));
        source.setSalePrice(null);
        when(domain.querySpuPage(any())).thenReturn(new Page<SpuVO>().setRecords(List.of(source)));

        var spu = service.supplierPendingPage(7L, new SpuPageReq()).getRecords().getFirst().getSpu();
        var mapper = new ObjectMapper().findAndRegisterModules();
        var json = mapper.valueToTree(spu);
        assertEquals("食品", json.path("industryName").asText());
        assertEquals("供应商甲", json.path("accountName").asText());
        assertEquals(mapper.valueToTree(source.getCreateTime()), json.path("createTime"));
        assertEquals(mapper.valueToTree(source.getUpdateTime()), json.path("updateTime"));
        assertEquals(mapper.valueToTree(Money.of(3100)), json.path("marketPrice"));
        assertEquals(json.path("marketPrice"), json.path("marketPriceBegan"));
        assertEquals(mapper.valueToTree(Money.of(3900)), json.path("marketPriceEnd"));
        assertEquals(Money.of(2000), spu.getSalePrice());
        assertEquals(Money.of(2000), spu.getSalePriceBegan());
        assertEquals(Money.of(2300), spu.getSalePriceEnd());
        assertEquals(Money.of(1800), spu.getSupplierPriceBegan());
    }

    @Test
    void pendingPageIntersectsRequestedIdsWithOwnedSuppliers() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        when(domain.querySpuPage(any())).thenReturn(new Page<SpuVO>());
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(20L));
        service.supplierPendingPage(7L, request);
        verify(domain).querySpuPage(argThat(q -> q.getIdList().equals(List.of(20L))
                && q.getAccountIdList().equals(List.of(10L)) && q.getAuditState() == AuditEnum.State.AUDITING));
        verifyNoInteractions(finance);
    }

    @Test
    void channelRejectStillDelegatesToFirstReviewAndIsIdempotent() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setAccountId(10L);
        spu.setAuditState(AuditEnum.State.AUDITING);
        when(spus.selectById(20L)).thenReturn(spu);
        service.rejectSupplierSpu(7L, 10L, 20L, "初审未通过");
        spu.setAuditState(AuditEnum.State.FAIL);
        service.rejectSupplierSpu(7L, 10L, 20L, "重复拒绝");
        verify(audit).firstReject(20L, "初审未通过");
        verifyNoMoreInteractions(audit);
    }

    @Test
    void channelFirstPassUsesChannelPricesAndRetryPreservesReview() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setAccountId(10L);
        spu.setAuditState(AuditEnum.State.AUDITING);
        when(spus.selectById(20L)).thenReturn(spu);
        Map<Long, String> prices = Map.of(123L, "19.90");
        service.approveSupplierSpu(7L, 10L, 20L, prices);
        spu.setAuditState(AuditEnum.State.SUCCESS);
        spu.setPlatformAuditFlag(CommonEnum.YesOrNo.YES);
        service.approveSupplierSpu(7L, 10L, 20L, Map.of());
        verify(audit).firstPass(20L, prices);
        verifyNoMoreInteractions(audit);
        verify(spus, never()).update(any(), any());
    }

    @Test
    void editDoesNotAllowRequestToSetApprovalAndReopensPlatformReview() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setAccountId(10L);
        spu.setAuditState(AuditEnum.State.SUCCESS);
        when(spus.selectById(20L)).thenReturn(spu);
        SupplierSpuEditReq request = new SupplierSpuEditReq();
        request.setSpuId(20L);
        request.setSupplierId(10L);
        SpuDTO patch = new SpuDTO();
        patch.setAuditState(AuditEnum.State.FAIL);
        request.setSpu(patch);
        service.syncSupplierSpuEdit(7L, request);
        verify(domain).spuUpdate(patch);
        assertNull(patch.getAuditState());
        verify(spus).resetPlatformAudit(20L);
    }

    @Test
    void draftCannotCreateZeroProfitGoods() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        PlatformSpuDO draft = new PlatformSpuDO();
        draft.setAccountId(10L);
        draft.setAuditState(AuditEnum.State.CUSTOM);
        when(spus.selectById(20L)).thenReturn(draft);
        assertThrows(BusinessException.class, () -> service.createZeroProfitStoreGoods(7L, 10L, 20L));
        verifyNoInteractions(store);
    }

    @Test
    void boundMarketIsAdditionalToOwnedScopeAndStillFilteredById() {
        PlatformSpuAuditServiceTest.initTableInfo();
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        configureScope(ChannelEnum.PalletScope.BIND_ALL_MARKET);
        when(spus.selectPage(any(), any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<PlatformSpuDO> wrapper = invocation.getArgument(1);
            String sql = wrapper.getSqlSegment();
            assertTrue(sql.contains(" OR (platform_audit_flag"), sql);
            assertTrue(sql.contains("account_id IN"));
            assertTrue(sql.contains("AND id IN"));
            assertTrue(sql.contains("account_id NOT IN"));
            assertTrue(wrapper.getParamNameValuePairs().values().containsAll(List.of("AUTHORIZED", "EXCLUSIVE")));
            assertFalse(wrapper.getParamNameValuePairs().containsValue("GENERAL"));
            assertTrue(wrapper.getParamNameValuePairs().values().containsAll(List.of(20L, 10L, 7L)));
            return new Page<PlatformSpuDO>();
        });
        SpuPageReq request = new SpuPageReq();
        request.setSpuIdList(List.of(20L));
        service.supplierPage(7L, request);
        verify(spus).selectPage(any(), any());
    }

    @Test
    void ownApprovalAloneDoesNotGrantExclusiveMarketAccess() {
        PlatformSpuDO owned = eligible(20L, 10L, null);
        when(spus.selectById(20L)).thenReturn(owned);
        mockMarket();
        assertThrows(BusinessException.class, () -> service.createZeroProfitStoreGoods(7L, 10L, 20L));
        verifyNoInteractions(store);
    }

    @Test
    void pageReturnsEffectivePurchasePricesWithoutChangingSourceSkus() {
        mockMarket(eligible(20L, 10L, Money.of(5000)), eligible(21L, 11L, Money.of(3000)));
        SpuVO own = product(20L);
        own.setFreightTemplateId(999L);
        var freight = new FreightTemplateInfo();
        freight.setName("华东");
        own.setFreightTemplate(freight);
        SpuVO other = product(21L);
        when(store.purchaseVoucherSpuIds(argThat(q -> q.getChannelId().equals(7L)
                && q.getSpuIdList().equals(List.of(20L, 21L))))).thenReturn(List.of(20L));
        var records = service.supplierPage(7L, new SpuPageReq()).getRecords();
        assertTrue(records.getFirst().getChoose());
        assertFalse(records.getLast().getChoose());
        var ownDetail = records.getFirst();
        assertEquals(999L, ownDetail.getSpu().getFreightTemplateId());
        assertEquals(freight, ownDetail.getSpu().getFreightTemplate());
        assertFalse(ownDetail.getSpu().getAuthorized());
        assertEquals(Money.of(1800), ownDetail.getSkuList().getFirst().getSupplyPrice());
        assertEquals(Money.of(1900), ownDetail.getSkuList().getLast().getSupplyPrice());
        assertEquals(Money.of(2000), ownDetail.getSkuList().getFirst().getSalePrice());
        assertEquals(Money.of(2300), ownDetail.getSkuList().getLast().getSalePrice());
        assertTrue(ownDetail.getSkuList().stream().allMatch(sku -> sku.getSalePrice().greaterThan(sku.getSupplyPrice())));
        assertEquals(Money.of(1800), ownDetail.getSpu().getSupplierPriceBegan());
        assertEquals(Money.of(1900), ownDetail.getSpu().getSupplierPriceEnd());
        assertEquals(Money.of(2000), ownDetail.getSpu().getSalePrice());
        assertEquals(Money.of(2000), ownDetail.getSpu().getSalePriceBegan());
        assertEquals(Money.of(2300), ownDetail.getSpu().getSalePriceEnd());
        assertTrue(records.getLast().getSpu().getAuthorized());
        assertEquals(Money.of(3000), records.getLast().getSpu().getSalePrice());
        assertEquals(Money.of(3000), records.getLast().getSpu().getSupplierPriceBegan());
        assertEquals(Money.of(3000), records.getLast().getSpu().getSalePriceEnd());
        records.getLast().getSkuList().forEach(sku -> {
            assertEquals(Money.of(3000), sku.getSupplyPrice());
            assertEquals(Money.of(3000), sku.getSalePrice());
        });
        assertEquals(Money.of(1800), own.getSkuList().getFirst().getSupplyPrice());
        assertEquals(Money.of(2300), other.getSkuList().getLast().getSalePrice());
    }

    @Test
    void mixedSelectionDeduplicatesAndUsesOnlyZeroProfitVouchers() {
        mockMarket(eligible(20L, 10L, Money.of(5000)), eligible(21L, 11L, Money.of(3000)));
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of("20", "21", "20"));
        service.select(7L, request);
        verify(store).createZeroProfitStoreGoods(argThat(r -> r.getChannelId().equals(7L)
                && r.getSpuId().equals(20L) && r.getPurchasePrice() == null));
        verify(store).createZeroProfitStoreGoods(argThat(r -> r.getChannelId().equals(7L)
                && r.getSpuId().equals(21L) && Money.of(3000).equals(r.getPurchasePrice())));
        verifyNoMoreInteractions(store);
    }

    @Test
    void unavailableOrUnpricedMarketItemPreventsPartialSelection() {
        PlatformSpuDO owned = eligible(20L, 10L, null);
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of("20", "21"));
        mockMarket(owned);
        assertThrows(BusinessException.class, () -> service.select(7L, request));
        mockMarket(owned, eligible(21L, 11L, null));
        assertThrows(BusinessException.class, () -> service.select(7L, request));
        verifyNoInteractions(store);
    }

    @Test
    void orderValidatesAllDistinctSkusAndSpusWithoutCreatingVouchers() {
        PlatformSpuDO owned = eligible(20L, 10L, null);
        owned.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        mockMarket(owned, eligible(21L, 11L, Money.of(3000)));
        when(domain.skuVOList(any())).thenReturn(List.of(sku(1L, 20L), sku(2L, 20L), sku(3L, 21L)));
        service.requirePurchasableSkus(7L, List.of(1L, 2L, 3L, 1L));
        verify(domain).skuVOList(argThat(q -> q.getIdList().equals(List.of(1L, 2L, 3L))));
        verify(spus).selectPage(argThat(page -> page.getSize() == 2), any());
        verifyNoInteractions(store);
    }

    @Test
    void orderRejectsMissingSkuOrRevokedMarketOrUnapprovedPrice() {
        when(domain.skuVOList(any())).thenReturn(List.of(sku(1L, 21L)));
        mockMarket();
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L, 2L)));
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        PlatformSpuDO authorized = eligible(21L, 11L, Money.of(3000));
        authorized.setPlatformAuditFlag(null);
        mockMarket(authorized);
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        authorized.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        authorized.setPlatformAuditFlag(CommonEnum.YesOrNo.YES);
        authorized.setPlatformSalePrice(Money.ZERO);
        assertThrows(BusinessException.class, () -> service.requirePurchasableSkus(7L, List.of(1L)));
        verifyNoInteractions(store);
    }

    private SkuVO sku(Long id, Long spuId) {
        SkuVO sku = new SkuVO();
        sku.setId(id);
        sku.setSpuId(spuId);
        return sku;
    }

    @Test
    void singleAndBatchVoucherCreationShareTheChannelLock() throws InterruptedException {
        RedissonClient redis = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redis.getLock("DistributedLock:platform:spu:voucher:7")).thenReturn(lock);
        when(lock.tryLock(3, -1, TimeUnit.SECONDS)).thenReturn(true);
        when(lock.isLocked()).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        AspectJProxyFactory factory = new AspectJProxyFactory(service);
        factory.addAspect(new DistributedLockAspect(redis));
        PlatformOpenapiSpuService proxy = factory.getProxy();
        PlatformSpuDO owned = eligible(20L, 10L, null);
        mockMarket(owned);
        when(spus.selectById(20L)).thenReturn(owned);
        SpuSelectReq request = new SpuSelectReq();
        request.setSpuIdList(List.of("20"));
        proxy.select(7L, request);
        proxy.createZeroProfitStoreGoods(7L, 10L, 20L);
        var sequence = inOrder(lock, store);
        for (int i = 0; i < 2; i++) {
            sequence.verify(lock).tryLock(3, -1, TimeUnit.SECONDS);
            sequence.verify(store).createZeroProfitStoreGoods(any());
            sequence.verify(lock).unlock();
        }
    }

    private void configureScope(ChannelEnum.PalletScope scope) {
        ChannelConfigRes config = ChannelConfigRes.init(7L);
        config.setPalletScope(scope);
        when(finance.queryChannelConfig(any())).thenReturn(config);
    }

    private void mockMarket(PlatformSpuDO... rows) {
        PlatformSpuAuditServiceTest.initTableInfo();
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        configureScope(ChannelEnum.PalletScope.BIND_ALL_MARKET);
        when(spus.selectPage(any(), any())).thenReturn(new Page<PlatformSpuDO>().setRecords(List.of(rows)));
    }

    private PlatformSpuDO eligible(Long id, Long supplier, Money platformPrice) {
        PlatformSpuDO row = new PlatformSpuDO();
        row.setId(id);
        row.setAccountId(supplier);
        row.setAuditState(AuditEnum.State.SUCCESS);
        row.setPlatformAuditFlag(platformPrice == null ? null : CommonEnum.YesOrNo.YES);
        row.setPlatformSalePrice(platformPrice);
        return row;
    }

    private SpuVO product(Long id) {
        SpuVO spu = new SpuVO();
        spu.setId(id);
        spu.setSalePrice(Money.of(2000));
        SpuExpandVO expand = new SpuExpandVO();
        expand.setSupplierPriceBegan(Money.of(1800));
        expand.setSupplierPriceEnd(Money.of(1900));
        expand.setSalePriceBegan(Money.of(2000));
        expand.setSalePriceEnd(Money.of(2300));
        spu.setExpand(expand);
        spu.setSkuList(List.of(2000, 2300).stream().map(price -> {
            SkuVO sku = new SkuVO();
            sku.setSalePrice(Money.of(price));
            sku.setSupplyPrice(Money.of(price == 2000 ? 1800 : 1900));
            return sku;
        }).toList());
        when(goods.spuVO(id, false)).thenReturn(spu);
        return spu;
    }

    @Test
    void settlementRequiresOwnershipOrPurchaseVoucher() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(10L));
        var spu = new PlatformSpuDO();
        spu.setId(22L);
        spu.setAccountId(11L);
        when(spus.supplierProducts(List.of(11L))).thenReturn(List.of(spu));
        when(store.purchaseVoucherSpuIds(any())).thenReturn(List.of(), List.of(22L));
        var ids = List.of(10L, 11L);
        assertThrows(BusinessException.class, () -> service.settlementConfigs(7L, ids));
        verifyNoInteractions(supplierDomain);
        var supplier = new SupplierDTO();
        supplier.setId(11L);
        var config = new com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO();
        config.setOrderTypeDay(3);
        config.setLimitAmount(Money.of("100"));
        supplier.setPeriodSetConfig(config);
        when(supplierDomain.listByIds(ids)).thenReturn(List.of(supplier));
        var result = service.settlementConfigs(7L, ids);
        assertEquals(10L, result.getFirst().getId());
        assertNull(result.getFirst().getConfig());
        assertEquals(3, result.getLast().getConfig().getOrderTypeDay());
        assertNull(result.getLast().getConfig().getLimitAmount());
    }

    @Test
    void supplierDetailAndRefundAddressRespectChannelScope() {
        when(suppliers.selectIdsByChannelId(7L)).thenReturn(List.of(37L));
        var supplier = new SupplierDTO();
        supplier.setId(37L);
        supplier.setName("供应商甲");
        when(supplierDomain.getById(37L)).thenReturn(supplier);
        assertEquals("供应商甲", service.supplierDetail(7L, 37L).getName());
        assertNull(service.refundAddress(7L, 37L).getReceiveAddressVO());
        supplier.setReceiveAddress("""
                {"shipName":"收件人","shipPhone":"123","shipArea":"上海","shipAddress":"测试路"}
                """);
        var address = service.refundAddress(7L, 37L);
        assertEquals(37L, address.getId());
        assertEquals("测试路", address.getReceiveAddressVO().getShipAddress());
        assertThrows(BusinessException.class, () -> service.supplierDetail(7L, 38L));
        assertThrows(BusinessException.class, () -> service.refundAddress(7L, 38L));
        verify(supplierDomain, never()).getById(38L);
    }
}
