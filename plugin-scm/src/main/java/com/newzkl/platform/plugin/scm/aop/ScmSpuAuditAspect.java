package com.newzkl.platform.plugin.scm.aop;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditPassCommand;
import com.newzkl.platform.plugin.audit.action.cmd.SpuAuditRefuseCommand;
import com.newzkl.platform.plugin.scm.application.service.SpuAuditService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * SCM 供应商商品初审与取消选品校验
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class ScmSpuAuditAspect {

    private static final String CONTROLLER = "com.newzkl.platform.plugin.audit.action.SpuAuditController.";

    private final SpuAuditService auditService;

    /**
     * 查询当前渠道的待审商品，纯历史查询沿用原入口
     *
     * @param joinPoint 原审核列表调用
     * @param query 商品筛选条件
     * @return 审核商品分页
     * @throws Throwable 原审核列表调用异常
     */
    @Around("execution(* " + CONTROLLER + "page(..)) && args(query)")
    public Object page(ProceedingJoinPoint joinPoint, SpuQuery query) throws Throwable {
        if (CollUtil.isNotEmpty(query.getAuditStateList())
                && !query.getAuditStateList().contains(AuditEnum.State.AUDITING)) {
            return joinPoint.proceed();
        }
        return PlatformResult.success(auditService.pendingPage(query));
    }

    /**
     * 查询含原始 SKU 主键的待审详情
     *
     * @param spuId 平台商品 ID
     * @return 待审商品详情
     */
    @Around("execution(* " + CONTROLLER + "detail(..)) && args(spuId)")
    public PlatformResult<SpuVO> detail(Long spuId) {
        return PlatformResult.success(auditService.pendingDetail(spuId));
    }

    /**
     * 通过供应商商品初审
     *
     * @param command 商品及 SKU 调价信息
     * @return 操作结果
     */
    @Around("execution(* " + CONTROLLER + "pass(..)) && args(command)")
    public PlatformResult<String> pass(SpuAuditPassCommand command) {
        auditService.approveSupplierSpu(command.spuId(), null, command.skuSalePriceJson());
        return PlatformResult.success();
    }

    /**
     * 驳回供应商商品初审
     *
     * @param command 商品及驳回原因
     * @return 操作结果
     */
    @Around("execution(* " + CONTROLLER + "refuse(..)) && args(command)")
    public PlatformResult<String> refuse(SpuAuditRefuseCommand command) {
        auditService.rejectSupplierSpu(command.spuId(), null, command.reason());
        return PlatformResult.success();
    }

    /**
     * 校验普通取消选品的商品归属
     *
     * @param goodsId 由铺货记录解析的本地商品 ID
     */
    @Before("execution(* com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain.cancelSelected(..))"
            + " && args(goodsId, ..)")
    public void beforeCancelSelected(Long goodsId) {
        auditService.checkCancelable(goodsId);
    }
}
