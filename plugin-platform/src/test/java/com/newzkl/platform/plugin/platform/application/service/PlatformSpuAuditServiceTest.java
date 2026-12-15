package com.newzkl.platform.plugin.platform.application.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuExpandVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.application.service.impl.PlatformSpuPriceServiceImpl;
import com.newzkl.platform.plugin.platform.infrastructure.aop.PlatformSpuAuditAspect;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditPassReq;
import com.newzkl.platform.plugin.platform.model.req.PlatformSpuAuditRejectReq;
import com.newzkl.platform.plugin.platform.service.PlatformSpuAuditFacade;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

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
    void reviewOnlyWritesPlatformPriceAndReviewFields() {
        when(platformSpuDAO.selectById(10L)).thenReturn(externalSpu());
        when(platformSpuDAO.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<PlatformSpuDO> update = invocation.getArgument(1);
            assertTrue(update.getSqlSegment().contains("platform_audit_state"));
            assertTrue(update.getSqlSegment().contains("audit_state ="));
            assertTrue(update.getSqlSet().contains("platform_sale_price="));
            for (String assignment : update.getSqlSet().split(",")) {
                assertTrue(assignment.trim().startsWith("platform_"), assignment);
            }
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.YES));
            assertTrue(update.getParamNameValuePairs().containsValue(AuditEnum.State.AUDITING));
            return 1;
        });
        service.pass(passReq(10L, 3000L));
        verifyNoInteractions(spuDomain, goodsQueryService);
    }

    @Test
    void reviewRejectionPreservesInitialApprovalAndDoesNotReturnSeats() {
        PlatformSpuAuditRejectReq req = new PlatformSpuAuditRejectReq();
        req.setSpuId(10L);
        req.setReason("不进入普通市场");
        when(platformSpuDAO.update(isNull(), any())).thenAnswer(invocation -> {
            LambdaUpdateWrapper<PlatformSpuDO> update = invocation.getArgument(1);
            assertTrue(update.getSqlSet().contains("platform_audit_reason="));
            assertFalse(update.getSqlSet().contains("sale_price"));
            assertTrue(update.getParamNameValuePairs().containsValue(AuditEnum.State.FAIL));
            assertTrue(update.getParamNameValuePairs().containsValue(CommonEnum.YesOrNo.NO));
            return 1;
        });
        service.reject(req);
        verifyNoInteractions(spuDomain, goodsQueryService);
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
        verify(platformSpuDAO).resetPlatformAudit(10L, AuditEnum.State.AUDITING);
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
        spu.setPlatformAuditState(AuditEnum.State.AUDITING);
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
