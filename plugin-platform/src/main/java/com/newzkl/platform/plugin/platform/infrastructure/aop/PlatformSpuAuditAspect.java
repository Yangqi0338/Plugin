package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 平台 SPU 审核数据落地切面
 *
 * <p>基础 {@code SpuDomain} 只负责通用审核状态流转；平台侧通过本切面初始化
 * {@link PlatformSpuDO} 的独立复审状态，同时清除兼容标记。</p>
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuAuditAspect {

    private final PlatformSpuDAO platformSpuDAO;

    /**
     * 初审通过后允许独立复审
     *
     * @param spu 审核通过的 SPU
     */
    @AfterReturning("execution(void com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditSuccess(..))"
            + " && args(spu, ..)")
    public void afterAuditSuccess(SpuVO spu) {
        platformSpuDAO.resetPlatformAudit(spu.getId(), AuditEnum.State.AUDITING);
    }

    /**
     * 初审拒绝后清除复审资格
     *
     * @param spu 审核拒绝的 SPU
     */
    @AfterReturning("execution(void com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditFail(..))"
            + " && args(spu, ..)")
    public void afterAuditFail(SpuVO spu) {
        platformSpuDAO.resetPlatformAudit(spu.getId(), null);
    }
}
