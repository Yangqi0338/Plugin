package com.newzkl.platform.plugin.scm.aop;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.plugin.openapi.platform.model.SpuPageReq;
import com.newzkl.platform.plugin.openapi.platform.model.SpuSelectReq;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import com.newzkl.platform.plugin.scm.service.PalletGoodsService;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 将 SCM 商品操作代理到 platform OpenAPI
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class PlatformSpuRemoteAspect {

    private final PlatformGateway platformGateway;

    /**
     * 代理供应商待审核商品分页
     *
     * @param joinPoint 被代理调用
     * @return 待审核商品分页
     * @throws Throwable 远程调用异常
     */
    @Around("execution(* com.newzkl.platform.plugin.scm.service.PalletGoodsService.supplierPendingSpuPage(..))")
    public Object supplierPendingSpuPage(ProceedingJoinPoint joinPoint) throws Throwable {
        SpuPageReq request = (SpuPageReq) joinPoint.getArgs()[0];
        return bindExternalIds(requirePage(platformGateway.getSupplierPendingSpuPage(request)));
    }

    /**
     * 代理自有供应商及授权商品分页
     *
     * @param joinPoint 被代理调用
     * @return 可选商品分页
     * @throws Throwable 远程调用异常
     */
    @Around("execution(* com.newzkl.platform.plugin.scm.service.PalletGoodsService.supplierSpuPage(..))")
    public Object supplierSpuPage(ProceedingJoinPoint joinPoint) throws Throwable {
        SpuPageReq request = (SpuPageReq) joinPoint.getArgs()[0];
        return bindExternalIds(requirePage(platformGateway.getSupplierSpuPage(request)));
    }

    /**
     * 代理加入选品
     *
     * @param joinPoint 被代理调用
     * @return 选品成功标记
     * @throws Throwable 远程调用异常
     */
    @Around("execution(* com.newzkl.platform.plugin.scm.service.PalletGoodsService.selectSupplierSpus(..))")
    public Object selectSupplierSpus(ProceedingJoinPoint joinPoint) throws Throwable {
        SpuSelectReq request = (SpuSelectReq) joinPoint.getArgs()[0];
        Boolean selected = platformGateway.selectSupplierSpus(request);
        if (!Boolean.TRUE.equals(selected)) {
            throw new IllegalStateException("platform 选品请求失败");
        }
        return selected;
    }

    private Page<ApiSpuDetailVO> requirePage(Page<ApiSpuDetailVO> page) {
        if (page == null) {
            throw new IllegalStateException("platform 商品分页请求失败");
        }
        return page;
    }

    private Page<ApiSpuDetailVO> bindExternalIds(Page<ApiSpuDetailVO> page) {
        page.getRecords().forEach(PalletGoodsService::bindExternalIds);
        return page;
    }
}
