package com.newzkl.platform.plugin.audit.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierGoodsSeatRpcReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.audit.domain.adapt.api.GoodsSeatApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link GoodsSeatApi} 出站实现, 经 {@link GoodsSeatFacade} 跨域扣减/返还商品位
 *
 * <p>单体下与 finance 同上下文, 由 {@code @RpcReference} 直接注入; 拆服务后走
 * Dubbo consumer, 消费方零改动</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class GoodsSeatApiImpl implements GoodsSeatApi {

    @RpcReference
    private GoodsSeatFacade goodsSeatFacade;

    @Override
    public void subGoodsSeatForSpuSubmit(Long supplierId, String spuCode) {
        goodsSeatFacade.supplierSubmitSubGoodsSeat(SupplierGoodsSeatRpcReq.of(supplierId, spuCode));
    }

    @Override
    public void addGoodsSeatForAuditFail(Long supplierId, String spuCode) {
        goodsSeatFacade.goodsAuditFailAddGoodsSeat(SupplierGoodsSeatRpcReq.of(supplierId, spuCode));
    }
}
