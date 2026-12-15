package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSupplierDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自营平台 SPU 上下架租户守卫
 *
 * <p>平台账号只能上下架自身租户或自身租户供应商的 SPU；平台复审不走这里。</p>
 *
 * @author KC
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuTenantGuardAspect {

    private final PlatformSpuDAO platformSpuDAO;
    private final PlatformSupplierDAO platformSupplierDAO;

    /**
     * 上下架前校验租户归属
     *
     * @param spuIdList SPU 列表
     */
    @Before("execution(* com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuUp(..))"
            + " && args(enable, spuIdList)")
    public void checkTenant(Object enable, List<Long> spuIdList) {
        Long tenantId = TenantContext.get();
        if (tenantId == null || spuIdList == null || spuIdList.isEmpty()) {
            return;
        }
        for (Long spuId : spuIdList) {
            if (spuId == null) {
                continue;
            }
            PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
            if (spu == null) {
                continue;
            }
            if (isOwnTenant(tenantId, spu)) {
                continue;
            }
            log.warn("[PlatformSpuTenantGuard] 拒绝操作非自身租户 SPU, tenantId={}, spuId={}, spuTenantId={}",
                    tenantId, spuId, spu.getTenantId());
            ThrowsException.exception(BaseErrorCode.NO_AUTH, "无权操作其他租户的商品");
        }
    }

    private boolean isOwnTenant(Long tenantId, PlatformSpuDO spu) {
        if (tenantId.equals(spu.getTenantId())) {
            return true;
        }
        if (spu.getAccountId() == null) {
            return false;
        }
        PlatformSupplierDO supplier = platformSupplierDAO.selectById(spu.getAccountId());
        return supplier != null && tenantId.equals(supplier.getTenantId());
    }
}
