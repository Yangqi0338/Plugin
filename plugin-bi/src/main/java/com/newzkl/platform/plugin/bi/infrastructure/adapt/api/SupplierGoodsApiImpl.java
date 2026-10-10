package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import org.springframework.stereotype.Component;

/**
 * 供应商商品查询适配器
 */
@Component
public class SupplierGoodsApiImpl implements SupplierGoodsApi {
    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public long countPendingAudit(Long accountId) {
        if (accountId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "供应商账号不能为空");
        }
        SpuQuery query = new SpuQuery();
        query.setAccountId(accountId);
        query.setAuditState(AuditEnum.State.AUDITING);
        return spuFacade.countSpu(query);
    }
}
