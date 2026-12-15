package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.market.facade.MarketRelationFacade;
import com.newzkl.platform.base.biz.market.facade.model.MarketSpuPublishRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.TenantDomain;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SPU 上架/审核通过发布到市场切面
 *
 * @author KC
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PublishSpuToMarketAspect {

    private final PlatformSpuDAO platformSpuDAO;

    private final TenantDomain tenantDomain;

    @RpcReference
    private MarketRelationFacade marketRelationFacade;

    /**
     * 拦截商品上下架
     */
    @AfterReturning("execution(int com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuUp(..))")
    public void publishToMarketAfterSpuUp(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length < 2) {
            return;
        }
        Object enableObj = args[0];
        Object spuIdListObj = args[1];
        if (!(enableObj instanceof CommonEnum.YesOrNo) || !(spuIdListObj instanceof List)) {
            return;
        }
        if ((CommonEnum.YesOrNo) enableObj != CommonEnum.YesOrNo.YES) {
            return;
        }
        for (Object spuId : (List<?>) spuIdListObj) {
            if (spuId instanceof Long id) {
                publishToExclusiveMarket(id);
            }
        }
    }

    /**
     * 供应商商品初审通过后直接进入租户专属市场
     *
     * @param joinPoint 切点
     */
    @AfterReturning("execution(void com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditSuccess(..))")
    public void publishToMarketAfterAuditSuccess(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0 || !(args[0] instanceof SpuVO spu)) {
            return;
        }
        if (spu.getId() != null) {
            publishToExclusiveMarket(spu.getId());
        }
    }

    /**
     * 发布 SPU 到租户专属市场
     *
     * @param spuId SPU ID
     */
    private void publishToExclusiveMarket(Long spuId) {
        boolean previousIgnore = TenantContext.isIgnore();
        TenantContext.setIgnore(true);
        try {
            PlatformSpuDO platformSpuDO = platformSpuDAO.selectById(spuId);
            if (platformSpuDO == null || platformSpuDO.getTenantId() == null) {
                return;
            }
            Long channelId = tenantDomain.resolveChannelIdByTenantId(platformSpuDO.getTenantId());
            if (channelId == null) {
                log.warn("[PublishToMarket] 租户 {} 未关联渠道账号, spuId={}", platformSpuDO.getTenantId(), spuId);
                return;
            }
            MarketSpuPublishRpcReq req = new MarketSpuPublishRpcReq();
            req.setChannelId(channelId);
            req.setSpuId(spuId);
            marketRelationFacade.publishSpuToExclusiveMarket(req);
            log.info("[PublishToMarket] SPU {} 发布到租户 {} 专属市场", spuId, platformSpuDO.getTenantId());
        } catch (Exception e) {
            log.error("[PublishToMarket] 发布商品到专属市场失败, spuId={}", spuId, e);
            throw new RuntimeException(e);
        } finally {
            if (!previousIgnore) {
                TenantContext.setIgnore(false);
            }
        }
    }
}
