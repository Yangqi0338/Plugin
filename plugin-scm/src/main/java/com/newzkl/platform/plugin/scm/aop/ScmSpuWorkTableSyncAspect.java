package com.newzkl.platform.plugin.scm.aop;

import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.audit.domain.SpuWorkTableDomain;
import com.newzkl.platform.plugin.audit.model.dto.SpuWorkTableDTO;
import com.newzkl.platform.plugin.openapi.platform.model.SupplierSpuEditReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * SCM 商品工单审核同步
 *
 * <p>A 侧工单审核通过、本地商品生效后，调用 P 侧内部 openapi 同步修改并进入平台复审。</p>
 *
 * @author KC
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class ScmSpuWorkTableSyncAspect {

    private final SpuWorkTableDomain spuWorkTableDomain;
    private final GoodsQueryService goodsQueryService;
    private final PlatformGateway platformGateway;

    /**
     * 工单通过后同步 P 侧
     *
     * @param joinPoint    切点
     * @param workTableId  工单 ID
     * @param skuSalePrice 销售价
     * @return 原方法结果
     * @throws Throwable 原方法异常
     */
    @Around("execution(* com.newzkl.platform.plugin.audit.application.SpuWorkTableService.pass(..))"
            + " && args(workTableId, skuSalePrice)")
    public Object syncAfterPass(ProceedingJoinPoint joinPoint, Long workTableId,
                                Map<String, String> skuSalePrice) throws Throwable {
        Object result = joinPoint.proceed();
        SpuWorkTableDTO workTable = spuWorkTableDomain.workTable(workTableId);
        if (workTable == null || workTable.getSpuId() == null) {
            return result;
        }
        SpuVO spuVO = goodsQueryService.spuVO(workTable.getSpuId());
        if (spuVO == null) {
            return result;
        }
        SupplierSpuEditReq request = new SupplierSpuEditReq();
        request.setSupplierId(workTable.getAccountId());
        request.setSpuId(workTable.getSpuId());
        request.setOperateTarget(workTable.getOperateTarget());
        request.setOperateType(workTable.getOperateType());
        SpuDTO spu = TransferUtils.transfer(spuVO, SpuDTO.class);
        spu.setId(workTable.getSpuId());
        request.setSpu(spu);
        Boolean synced = platformGateway.syncSupplierSpuEdit(workTable.getAccountId(), workTable.getSpuId(), request);
        ThrowsException.isTrue(!Boolean.TRUE.equals(synced), BaseErrorCode.NOT_SERVICE, "平台商品修改同步失败");
        log.info("[ScmWorkTable] 工单 {} 商品 {} 已同步平台", workTableId, workTable.getSpuId());
        return result;
    }
}
