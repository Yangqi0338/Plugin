package com.newzkl.platform.plugin.scm.aop;

import com.newzkl.platform.base.biz.order.model.support.api.SupplierRefundVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * SCM 订单售后供应商查询
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class ScmSupplierAfterSaleAspect {

    private final PlatformGateway gateway;

    /**
     * 查询售后单所属供应商
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商基本信息
     */
    @Around("execution(* com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi+.getSupplierVO(..)) && args(supplierId)")
    public SupplierOutVO supplierDetail(Long supplierId) {
        var detail = gateway.supplierDetail(supplierId);
        var supplier = new SupplierOutVO();
        supplier.setId(detail.getId());
        supplier.setName(detail.getName());
        supplier.setState(detail.getState());
        return supplier;
    }

    /**
     * 查询售后退货收件信息
     *
     * @param supplierId 供应商账号 ID
     * @return 供应商退货信息，未配置时收件地址为空
     */
    @Around("execution(* com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi+.supplierRefundVO(..)) && args(supplierId)")
    public SupplierRefundVO refundAddress(Long supplierId) {
        return gateway.refundAddress(supplierId);
    }
}
