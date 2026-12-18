package com.newzkl.platform.plugin.platform.application.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.platform.action.controller.PlatformSpuAuditController;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.aop.PlatformSpuAuditAspect;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO.SkuPrice;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditDetailRes;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditRes;
import com.newzkl.platform.plugin.platform.service.PlatformSpuAuditFacade;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 平台 SPU 审核通过规则测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("平台 SPU 审核")
class PlatformSpuAuditServiceTest {

    private static final Long PLATFORM_TENANT_ID = 1L;

    @Mock
    private PlatformSpuDAO platformSpuDAO;

    @Mock
    private SpuDomain spuDomain;

    @Mock
    private GoodsQueryService goodsQueryService;

    private PlatformSpuAuditService service;

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SpuExpandVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(SpuAttributeVO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(java.util.List.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "test"), PlatformSpuDO.class);
    }

    @BeforeEach
    void setUp() {
        service = new PlatformSpuAuditService(platformSpuDAO, spuDomain, goodsQueryService,
                new PlatformSpuPriceServiceImpl(platformSpuDAO));
    }

    @Test
    void workTableChangesReopenReviewAndClearFlag() {
        org.mockito.Mockito.doCallRealMethod().when(platformSpuDAO).resetPlatformAudit(10L);
        when(platformSpuDAO.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<PlatformSpuDO> update = invocation.getArgument(1);
            assertTrue(update.getSqlSegment().contains("id ="));
            assertTrue(update.getSqlSet().contains("platform_audit_flag="));
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.NO));
            assertFalse(update.getSqlSet().contains("platform_audit_state"));
            assertFalse(update.getSqlSet().contains("platform_audit_reason"));
            return 1;
        });
        new PlatformSpuAuditAspect(platformSpuDAO).onSaleChanged(new SpuSaleChangedByWorkTable(10L));
        verify(platformSpuDAO).update(isNull(), any());
    }

    @Test
    void reviewRoutesAreAdminOnlyAndOutsideSignedOpenapi() throws Exception {
        var controller = PlatformSpuAuditController.class;
        assertArrayEquals(new String[]{"/platform/spus/platformAudit"}, controller.getAnnotation(RequestMapping.class).value());
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, controller.getAnnotation(RoleLimit.class).client());
        var paths = java.util.Arrays.stream(controller.getDeclaredMethods())
                .map(method -> method.getAnnotation(PostMapping.class))
                .filter(java.util.Objects::nonNull)
                .flatMap(mapping -> java.util.Arrays.stream(mapping.value()))
                .sorted().toList();
        assertEquals(java.util.List.of("/pass"), paths);
        assertArrayEquals(new String[]{"/detail"}, controller.getMethod("detail", Long.class)
                .getAnnotation(GetMapping.class).value());
    }

    @ParameterizedTest
    @EnumSource(CommonEnum.YesOrNo.class)
    void reviewPageUsesSharedFiltersAndEnrichesOnlyCurrentPage(CommonEnum.YesOrNo flag) {
        var query = new SpuQuery();
        query.setPlatformAuditFlag(flag);
        var aspect = new PlatformSpuAuditAspect(platformSpuDAO);
        aspect.prepareReview(query);
        assertEquals(java.util.List.of(AuditEnum.State.SUCCESS), query.getAuditStateList());
        assertEquals(SpuEnum.ChannelType.SELECTION, query.getChannelType());
        assertEquals(AccountEnum.Identity.SUPPLIER, query.getIdentity());
        var wrapper = new LambdaQueryWrapper<PlatformSpuDO>();
        aspect.restrictReview(query, wrapper);
        assertTrue(wrapper.getSqlSegment().contains("tenant_id IN"));
        var item = new SpuAuditRes();
        item.setId(10L);
        item.setName("客户商品");
        var page = new Page<SpuAuditRes>(2, 10, 21);
        page.setRecords(java.util.List.of(item));
        var row = externalSpu();
        row.setPlatformSalePrice(Money.of("30"));
        row.setPlatformAuditFlag(flag == CommonEnum.YesOrNo.NO ? null : flag);
        when(platformSpuDAO.selectByIds(java.util.List.of(10L))).thenReturn(java.util.List.of(row));
        aspect.enrichReview(query, page);
        var result = (PlatformSpuAuditRes) page.getRecords().getFirst();
        assertEquals(21, page.getTotal());
        assertEquals("客户商品", result.getName());
        assertEquals(2L, result.getTenantId());
        assertEquals(row.getPlatformSalePrice(), result.getPlatformSalePrice());
        assertEquals(flag, result.getPlatformAuditFlag());
    }

    @Test
    void springProxiesApplyTenantScopeBeforePagingAndKeepSharedResult() {
        var aspect = new PlatformSpuAuditAspect(platformSpuDAO);
        var mapper = Mockito.mock(SpuDAO.class);
        when(mapper.getLw(any())).thenAnswer(call -> new BaseLambdaQueryWrapper<>(SpuDO.class));
        var daoFactory = new AspectJProxyFactory(mapper);
        daoFactory.setInterfaces(SpuDAO.class);
        daoFactory.addAspect(aspect);
        SpuDAO proxy = daoFactory.getProxy();
        var query = new SpuQuery();
        query.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        when(spuDomain.spuAuditPage(query)).thenAnswer(call -> {
            assertTrue(proxy.getLw(query).getSqlSegment().contains("tenant_id IN"));
            var row = new SpuAuditRes();
            row.setId(10L);
            return new Page<SpuAuditRes>().setRecords(java.util.List.of(row));
        });
        when(platformSpuDAO.selectByIds(java.util.List.of(10L))).thenReturn(java.util.List.of(externalSpu()));
        var factory = new AspectJProxyFactory(spuDomain);
        factory.setInterfaces(SpuDomain.class);
        factory.addAspect(aspect);
        SpuDomain domain = factory.getProxy();
        assertTrue(domain.spuAuditPage(query).getRecords().getFirst() instanceof PlatformSpuAuditRes);
    }

    @Test
    void ordinaryAuditAndMarketQueriesRemainUnchanged() {
        var aspect = new PlatformSpuAuditAspect(platformSpuDAO);
        var query = new SpuQuery();
        aspect.prepareReview(query);
        aspect.enrichReview(query, new Page<>());
        assertEquals(null, query.getIdentity());
        query.setPlatformAuditFlag(CommonEnum.YesOrNo.YES);
        var wrapper = new LambdaQueryWrapper<PlatformSpuDO>();
        aspect.restrictReview(query, wrapper);
        assertTrue(wrapper.getSqlSegment().isEmpty());
        verifyNoInteractions(platformSpuDAO);
    }

    @ParameterizedTest
    @NullSource
    @org.junit.jupiter.params.provider.ValueSource(strings = "30.25")
    void detailPreservesGoodsDataAndDoesNotSubstituteChannelPrice(String amount) {
        var row = externalSpu();
        row.setPlatformSalePrice(amount == null ? null : Money.of(amount));
        row.setPlatformAuditFlag(null);
        org.mockito.Mockito.doCallRealMethod().when(platformSpuDAO).selectReview(10L);
        when(platformSpuDAO.selectOne(any())).thenAnswer(call -> {
            LambdaQueryWrapper<PlatformSpuDO> condition = call.getArgument(0);
            assertTrue(condition.getSqlSegment().contains("tenant_id IN"));
            assertTrue(condition.getParamNameValuePairs().containsValue(AccountEnum.Identity.SUPPLIER));
            assertTrue(condition.getParamNameValuePairs().containsValue(AuditEnum.State.SUCCESS));
            return row;
        });
        var goods = new SpuVO();
        goods.setId(10L);
        goods.setSalePrice(row.getSalePrice());
        goods.setSkuList(java.util.List.of(new com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO()));
        when(goodsQueryService.spuVO(10L, true)).thenReturn(goods);
        var detail = service.detail(10L);
        assertEquals(1, detail.getSkuList().size());
        assertEquals(row.getSalePrice(), detail.getSalePrice());
        assertEquals(row.getPlatformSalePrice(), detail.getPlatformSalePrice());
        assertEquals(2L, detail.getTenantId());
        assertEquals(CommonEnum.YesOrNo.NO, detail.getPlatformAuditFlag());
    }

    @Test
    void detailRequiresEligibleCustomerGoods() {
        assertThrows(BusinessException.class, () -> service.detail(10L));
        verifyNoInteractions(goodsQueryService);
    }

    @Test
    void reviewUsesEachSkuFloorAndStoresMinimumForListing() {
        when(platformSpuDAO.selectReview(10L)).thenReturn(externalSpu());
        when(platformSpuDAO.lockSkuPrices(10L)).thenReturn(List.of(
                new SkuPrice(11L, Money.of("20"), null), new SkuPrice(12L, Money.of("40"), null)));
        var request = passReq(10L, null);
        request.setSkuPlatformSalePriceJson(Map.of(11L, Money.of("25.50"), 12L, Money.of("39.99")));
        assertThrows(BusinessException.class, () -> service.pass(request));
        request.setSkuPlatformSalePriceJson(Map.of(11L, Money.of("25.50"), 13L, Money.of("42.80")));
        assertThrows(BusinessException.class, () -> service.pass(request));
        verify(platformSpuDAO, never()).approveReview(any(), any());
        request.setSkuPlatformSalePriceJson(Map.of(11L, Money.of("25.50"), 12L, Money.of("42.80")));
        when(platformSpuDAO.approveReview(10L, Money.of("25.50"))).thenReturn(1);
        when(platformSpuDAO.updateSkuPrice(10L, 11L, Money.of("25.50"))).thenReturn(1);
        when(platformSpuDAO.updateSkuPrice(10L, 12L, Money.of("42.80"))).thenReturn(1);
        service.pass(request);
        verify(platformSpuDAO).approveReview(10L, Money.of("25.50"));
        verify(platformSpuDAO).updateSkuPrice(10L, 12L, Money.of("42.80"));
    }

    @Test
    void detailDistinguishesSkuPrices() {
        var spu = externalSpu();
        spu.setPlatformSalePrice(Money.of("25.50"));
        when(platformSpuDAO.selectReview(10L)).thenReturn(spu);
        when(platformSpuDAO.skuPrices(List.of(10L))).thenReturn(Map.of(11L, Money.of("25.50"), 12L, Money.of("42.80")));
        var goods = new SpuVO();
        goods.setSkuList(List.of(11L, 12L).stream().map(id -> {
            var sku = new com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO();
            sku.setId(id);
            return sku;
        }).toList());
        when(goodsQueryService.spuVO(10L, true)).thenReturn(goods);
        var detail = service.detail(10L);
        assertEquals(Money.of("42.80"), ((PlatformSpuAuditDetailRes.Sku) detail.getSkuList().getLast()).getPlatformSalePrice());
    }

    @Test
    void reviewOnlyWritesPlatformPriceAndReviewFields() {
        when(platformSpuDAO.selectReview(10L)).thenReturn(externalSpu());
        when(platformSpuDAO.lockSkuPrices(10L)).thenReturn(List.of(new SkuPrice(11L, Money.of("20"), null)));
        when(platformSpuDAO.updateSkuPrice(10L, 11L, Money.of("30"))).thenReturn(1);
        Mockito.doCallRealMethod().when(platformSpuDAO).approveReview(Mockito.eq(10L), any());
        when(platformSpuDAO.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<PlatformSpuDO> update = invocation.getArgument(1);
            assertFalse(update.getSqlSegment().contains("platform_audit_state"));
            assertTrue(update.getSqlSegment().contains("OR platform_audit_flag IS NULL"));
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.NO));
            assertTrue(update.getSqlSegment().contains("audit_state ="));
            assertTrue(update.getSqlSegment().contains("tenant_id IN"));
            assertFalse(TenantContext.isIgnore());
            assertEquals(2L, TenantContext.get());
            assertTrue(update.getSqlSet().contains("platform_sale_price="));
            for (String assignment : update.getSqlSet().split(",")) {
                assertTrue(assignment.trim().startsWith("platform_"), assignment);
            }
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.YES));
            assertFalse(update.getSqlSet().contains("platform_audit_state"));
            assertFalse(update.getSqlSet().contains("platform_audit_reason"));
            return 1;
        });
        TenantContext.runWithTenant(2L, () -> service.pass(passReq(10L, Money.of("30"))));
        verifyNoInteractions(spuDomain, goodsQueryService);
    }

    @Test
    void firstReviewStillRejectsAndClearsPlatformApproval() {
        SpuVO spu = new SpuVO();
        spu.setId(10L);
        when(goodsQueryService.spuVO(10L, true)).thenReturn(spu);
        service.firstReject(10L, "初审未通过");
        verify(spuDomain).spuAuditFail(spu, "初审未通过");
        new PlatformSpuAuditAspect(platformSpuDAO).afterAuditFail(spu);
        verify(platformSpuDAO).resetPlatformAudit(10L);
    }

    @Test
    void reviewCasRejectsNonPendingOrConcurrentDecision() {
        when(platformSpuDAO.selectReview(10L)).thenReturn(externalSpu());
        when(platformSpuDAO.lockSkuPrices(10L)).thenReturn(List.of(new SkuPrice(11L, Money.of("20"), null)));
        assertThrows(BusinessException.class, () -> service.pass(passReq(10L, Money.of("30"))));
        verifyNoInteractions(spuDomain);
    }

    @Test
    void localTenantUsesFirstPassWithoutPlatformPrice() {
        when(platformSpuDAO.selectById(10L)).thenReturn(ownSpu());
        SpuVO spu = new SpuVO();
        spu.setId(10L);
        when(goodsQueryService.spuVO(10L, true)).thenReturn(spu);
        SpuAuditPassRpcReq req = new SpuAuditPassRpcReq();
        req.setSpuId(10L);
        req.setSkuSalePriceMap(Map.of(11L, "20"));
        PlatformSpuAuditFacade facade = new PlatformSpuAuditFacade(service, platformSpuDAO);
        TenantContext.runWithTenant(PLATFORM_TENANT_ID, () -> facade.pass(req));
        verify(spuDomain).spuAuditSuccess(spu, req.getSkuSalePriceMap());
        new PlatformSpuAuditAspect(platformSpuDAO).afterAuditSuccess(spu);
        verify(platformSpuDAO).resetPlatformAudit(10L);
    }

    @Test
    void localTenantCannotFirstPassAnotherTenant() {
        when(platformSpuDAO.selectById(10L)).thenReturn(externalSpu());
        SpuAuditPassRpcReq req = new SpuAuditPassRpcReq();
        req.setSpuId(10L);
        PlatformSpuAuditFacade facade = new PlatformSpuAuditFacade(service, platformSpuDAO);
        assertThrows(BusinessException.class, () -> TenantContext.runWithTenant(PLATFORM_TENANT_ID, () -> facade.pass(req)));
        verifyNoInteractions(goodsQueryService, spuDomain);
    }

    @Test
    @DisplayName("平台价不能低于渠道价")
    void rejectLowerThanSalePrice() {
        PlatformSpuDO spu = externalSpu();
        when(platformSpuDAO.selectReview(10L)).thenReturn(spu);

        assertThrows(BusinessException.class,
                () -> service.pass(passReq(10L, Money.of("19.99"))));
    }

    private PlatformSpuDO externalSpu() {
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setId(10L);
        spu.setTenantId(2L);
        spu.setAuditState(AuditEnum.State.SUCCESS);
        spu.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        spu.setSalePrice(Money.of("20"));
        return spu;
    }

    private PlatformSpuDO ownSpu() {
        PlatformSpuDO spu = new PlatformSpuDO();
        spu.setId(10L);
        spu.setTenantId(PLATFORM_TENANT_ID);
        spu.setAuditState(AuditEnum.State.AUDITING);
        spu.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
        spu.setSalePrice(Money.of("20"));
        return spu;
    }

    private PlatformSpuAuditPassReq passReq(Long spuId, Money price) {
        PlatformSpuAuditPassReq req = new PlatformSpuAuditPassReq();
        req.setSpuId(spuId);
        req.setPlatformSalePrice(price);
        return req;
    }

    @Test
    void platformCannotOverrideAnotherTenantsChannelPriceEvenWhenTenantFilterIgnored() {
        PlatformSpuDO spu = externalSpu();
        spu.setDelFlag(0);
        when(platformSpuDAO.selectById(10L)).thenReturn(spu);
        PlatformSpuPriceServiceImpl prices = new PlatformSpuPriceServiceImpl(platformSpuDAO);
        TenantContext.runWithTenant(PLATFORM_TENANT_ID, () -> TenantContext.runIgnore(() ->
                assertThrows(BusinessException.class, () -> prices.setChannelSalePrice(10L, Money.of("40")))));
        verify(platformSpuDAO, never()).update(any(), any());
    }
}
