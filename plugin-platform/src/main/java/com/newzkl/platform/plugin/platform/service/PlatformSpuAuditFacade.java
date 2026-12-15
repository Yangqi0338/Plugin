package com.newzkl.platform.plugin.platform.service;

import com.newzkl.platform.base.biz.goods.facade.SpuAuditFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditPassRpcReq;
import com.newzkl.platform.base.biz.goods.facade.model.SpuAuditRefuseRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.platform.application.service.PlatformSpuAuditService;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 平台入口 SPU 审核实现
 *
 * <p>统一审核入口仅处理当前租户初审，平台复审使用独立入口。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class PlatformSpuAuditFacade implements SpuAuditFacade {

    private final PlatformSpuAuditService platformSpuAuditService;

    private final PlatformSpuDAO platformSpuDAO;

    @Override
    public void pass(SpuAuditPassRpcReq req) {
        requireLocalSpu(req.getSpuId());
        platformSpuAuditService.firstPass(req.getSpuId(), req.getSkuSalePriceMap());
    }

    @Override
    public void refuse(SpuAuditRefuseRpcReq req) {
        requireLocalSpu(req.getSpuId());
        platformSpuAuditService.firstReject(req.getSpuId(), req.getReason());
    }

    private void requireLocalSpu(Long spuId) {
        Long tenantId = TenantContext.get();
        ThrowsException.isNull(tenantId, BaseErrorCode.NO_AUTH, "缺少当前租户");
        PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
        ThrowsException.isTrue(spu == null || !tenantId.equals(spu.getTenantId()),
                BaseErrorCode.NO_AUTH, "只能初审当前租户商品");
    }
}
