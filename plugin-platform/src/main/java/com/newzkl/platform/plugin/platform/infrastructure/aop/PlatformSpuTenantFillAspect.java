package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSupplierDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 供应商 SPU 创建后补齐租户归属
 *
 * <p>供应商创建 SPU 时只带 accountId（供应商账号），平台侧按供应商所属租户
 * 回填 {@code spu.tenant_id}，供审核、发布、统计按租户隔离使用。</p>
 *
 * @author KC
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuTenantFillAspect {

    private final PlatformSpuDAO platformSpuDAO;
    private final PlatformSupplierDAO platformSupplierDAO;

    /**
     * SPU 创建成功后回填租户 ID
     *
     * @param spuId SPU ID
     */
    @AfterReturning(pointcut = "execution(* com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuCreate(..))",
            returning = "spuId")
    public void fillTenantId(Long spuId) {
        if (spuId == null) {
            return;
        }
        TenantContext.runIgnore(() -> {
            PlatformSpuDO spu = platformSpuDAO.selectById(spuId);
            if (spu == null || spu.getAccountId() == null || spu.getTenantId() != null) {
                return;
            }
            PlatformSupplierDO supplier = platformSupplierDAO.selectById(spu.getAccountId());
            if (supplier == null || supplier.getTenantId() == null) {
                return;
            }
            int updated = platformSpuDAO.update(null, new LambdaUpdateWrapper<PlatformSpuDO>()
                    .eq(PlatformSpuDO::getId, spuId)
                    .set(PlatformSpuDO::getTenantId, supplier.getTenantId()));
            if (updated != 1) {
                log.warn("[PlatformSpuTenantFill] SPU {} 回填 tenantId={} 影响行数={}",
                        spuId, supplier.getTenantId(), updated);
            }
        });
    }
}
