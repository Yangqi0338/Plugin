package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import org.springframework.context.event.EventListener;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 平台 SPU 审核数据落地切面
 *
 * <p>基础 {@code SpuDomain} 只负责通用审核状态流转；平台侧在初审或销售数据变更后重置复审标记。</p>
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuAuditAspect {

    private final PlatformSpuDAO platformSpuDAO;

    /** 工单修改销售数据后，清除旧复审结果并重新进入待审列表。 */
    @EventListener
    public void onSaleChanged(SpuSaleChangedByWorkTable event) {
        platformSpuDAO.resetPlatformAudit(event.spuId());
    }

    /**
     * 初审通过后允许独立复审
     *
     * @param spu 审核通过的 SPU
     */
    @AfterReturning("execution(void com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditSuccess(..))"
            + " && args(spu, ..)")
    public void afterAuditSuccess(SpuVO spu) {
        platformSpuDAO.resetPlatformAudit(spu.getId());
    }

    /**
     * 初审拒绝后清除复审资格
     *
     * @param spu 审核拒绝的 SPU
     */
    @AfterReturning("execution(void com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditFail(..))"
            + " && args(spu, ..)")
    public void afterAuditFail(SpuVO spu) {
        platformSpuDAO.resetPlatformAudit(spu.getId());
    }
}
