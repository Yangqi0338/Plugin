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
 * 客户商品平台复审
 *
 * <p>初审或销售数据变更后，商品需重新复审</p>
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuAuditAspect {

    private final PlatformSpuDAO platformSpuDAO;

    private static final String AUDIT_PAGE = "execution(* com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain.spuAuditPage(..)) && args(query)";

    /**
     * 设置客户商品复审筛选条件
     *
     * @param query 商品审核查询条件
     */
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

    /**
     * 限定客户商品复审范围
     *
     * @param query   商品审核查询条件
     * @param wrapper 商品筛选条件
     */
    @AfterReturning(pointcut = "execution(* com.newzkl.platform.base.biz.goods.infrastructure.dao.SpuDAO.getLw(..)) && args(query)",
            returning = "wrapper")
    public void restrictReview(SpuQuery query, LambdaQueryWrapper<?> wrapper) {
        if (query != null && query.getReturnType() == PlatformSpuAuditRes.class) {
            wrapper.apply(PlatformSpuDAO.CUSTOMER_SCOPE);
        }
    }

    /**
     * 补充客户商品的归属和平台售价
     *
     * @param query 商品审核查询条件
     * @param page  商品审核分页结果
     */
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

    /**
     * 销售数据变更后重置商品复审状态
     *
     * @param event 商品销售数据变更事件
     */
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
