package com.newzkl.platform.plugin.platform.infrastructure.aop;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuSaleChangedByWorkTable;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSpuDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSpuDO;
import com.newzkl.platform.plugin.platform.model.res.PlatformSpuAuditRes;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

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

    private static final String AUDIT_PAGE = "execution(* com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditPage(..)) && args(query)";

    /** 仅审核列表显式传复审标记时启用，市场选品也使用同一标记。 */
    @Before(AUDIT_PAGE)
    public void prepareReview(SpuQuery query) {
        if (query.getPlatformAuditFlag() == null) {
            return;
        }
        query.setReturnType(PlatformSpuAuditRes.class);
        query.setAuditStateList(List.of(AuditEnum.State.SUCCESS));
        query.setChannelType(SpuEnum.ChannelType.SELECTION);
        query.setIdentity(AccountEnum.Identity.SUPPLIER);
    }

    /** 在分页及总数查询前限定客户范围，沿用当前域名的租户上下文。 */
    @AfterReturning(pointcut = "execution(* com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO.getLw(..)) && args(query)",
            returning = "wrapper")
    public void restrictReview(SpuQuery query, LambdaQueryWrapper<?> wrapper) {
        if (query != null && query.getReturnType() == PlatformSpuAuditRes.class) {
            wrapper.apply(PlatformSpuDAO.CUSTOMER_SCOPE);
        }
    }

    /** 一次批量读取本页的总平台字段，保留原列表顺序和总数。 */
    @AfterReturning(pointcut = AUDIT_PAGE, returning = "page")
    public void enrichReview(SpuQuery query, Page<SpuAuditRes> page) {
        if (query.getReturnType() != PlatformSpuAuditRes.class || page.getRecords().isEmpty()) {
            return;
        }
        var ids = page.getRecords().stream().map(SpuAuditRes::getId).toList();
        var prices = platformSpuDAO.selectByIds(ids).stream().collect(Collectors.toMap(PlatformSpuDO::getId, row -> row));
        page.setRecords(page.getRecords().stream().<SpuAuditRes>map(row -> {
            var result = TransferUtils.transfer(row, PlatformSpuAuditRes.class);
            var source = prices.get(row.getId());
            if (source != null) {
                result.setTenantId(source.getTenantId());
                result.setPlatformSalePrice(source.getPlatformSalePrice());
                result.setPlatformAuditFlag(source.getPlatformAuditFlag());
            }
            if (result.getPlatformAuditFlag() == null) {
                result.setPlatformAuditFlag(CommonEnum.YesOrNo.NO);
            }
            return result;
        }).toList());
    }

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
