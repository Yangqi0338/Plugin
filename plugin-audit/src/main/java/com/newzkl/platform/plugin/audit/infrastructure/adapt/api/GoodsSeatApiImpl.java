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
