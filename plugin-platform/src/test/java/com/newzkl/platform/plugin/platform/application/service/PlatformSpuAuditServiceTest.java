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
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.action.controller.PlatformSpuAuditController;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.aop.PlatformSpuAuditAspect;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPageReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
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
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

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
        service = new PlatformSpuAuditService(platformSpuDAO, spuDomain, goodsQueryService);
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
    void reviewRoutesAreAdminOnlyAndOutsideSignedOpenapi() {
        var controller = PlatformSpuAuditController.class;
        assertArrayEquals(new String[]{"/platform/spus/platformAudit"}, controller.getAnnotation(RequestMapping.class).value());
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, controller.getAnnotation(RoleLimit.class).client());
        var paths = java.util.Arrays.stream(controller.getDeclaredMethods())
                .map(method -> method.getAnnotation(PostMapping.class))
                .filter(java.util.Objects::nonNull)
                .flatMap(mapping -> java.util.Arrays.stream(mapping.value()))
                .sorted().toList();
        assertEquals(java.util.List.of("/page", "/pass"), paths);
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(CommonEnum.YesOrNo.class)
    void reviewPageDefaultsToPendingOrFiltersByExplicitFlag(CommonEnum.YesOrNo flag) {
        PlatformSpuAuditPageReq request = new PlatformSpuAuditPageReq();
        request.setPlatformAuditFlag(flag);
        PlatformSpuDO row = externalSpu();
        row.setPlatformAuditFlag(flag);
        when(platformSpuDAO.selectPage(any(Page.class), any())).thenAnswer(invocation -> {
            LambdaQueryWrapper<PlatformSpuDO> wrapper = invocation.getArgument(1);
            String sql = wrapper.getSqlSegment();
            assertTrue(wrapper.getParamNameValuePairs().containsValue(AuditEnum.State.SUCCESS));
            assertFalse(sql.contains("platform_audit_state"));
            assertTrue(sql.contains("platform_audit_flag ="));
            assertEquals(flag != CommonEnum.YesOrNo.YES, sql.contains("OR platform_audit_flag IS NULL"));
            assertTrue(wrapper.getParamNameValuePairs().containsValue(flag == null ? CommonEnum.YesOrNo.NO : flag));
            return new Page<PlatformSpuDO>().setRecords(java.util.List.of(row));
        });
        assertEquals(flag == null ? CommonEnum.YesOrNo.NO : flag, service.pendingPage(request).getRecords().getFirst().getPlatformAuditFlag());
    }

    @Test
    void reviewOnlyWritesPlatformPriceAndReviewFields() {
        when(platformSpuDAO.selectById(10L)).thenReturn(externalSpu());
        when(platformSpuDAO.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<PlatformSpuDO> update = invocation.getArgument(1);
            assertFalse(update.getSqlSegment().contains("platform_audit_state"));
            assertTrue(update.getSqlSegment().contains("OR platform_audit_flag IS NULL"));
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.NO));
            assertTrue(update.getSqlSegment().contains("audit_state ="));
            assertTrue(update.getSqlSet().contains("platform_sale_price="));
            for (String assignment : update.getSqlSet().split(",")) {
                assertTrue(assignment.trim().startsWith("platform_"), assignment);
            }
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.YES));
            assertFalse(update.getSqlSet().contains("platform_audit_state"));
            assertFalse(update.getSqlSet().contains("platform_audit_reason"));
            return 1;
        });
        service.pass(passReq(10L, 3000L));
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
        when(platformSpuDAO.selectById(10L)).thenReturn(externalSpu());
        assertThrows(BusinessException.class, () -> service.pass(passReq(10L, 3000L)));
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
        when(platformSpuDAO.selectById(10L)).thenReturn(spu);

        assertThrows(BusinessException.class,
                () -> service.pass(passReq(10L, 1999L)));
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

    private PlatformSpuAuditPassReq passReq(Long spuId, Long price) {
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
                assertThrows(BusinessException.class, () -> prices.setChannelSalePrice(10L, 4000L))));
        verify(platformSpuDAO, never()).update(any(), any());
    }
}
