package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.audit.facade.SpuWorkTableFacade;
import com.newzkl.platform.plugin.audit.facade.model.SpuWorkTableRpcQuery;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierWorkTableCountApi;
import org.springframework.stereotype.Component;

/**
 * 供应商待审核工单计数出站端口实现
 *
 * <p>经 plugin-audit 工单 facade(其基础设施层实现) 统计该供应商待审核(AUDITING)工单数,
 * 不触碰其 domain</p>
 */
@Component
public class SupplierWorkTableCountApiImpl implements SupplierWorkTableCountApi {

    @RpcReference
    private SpuWorkTableFacade spuWorkTableFacade;

    @Override
    public int countPendingWorkOrder(Long accountId) {
        return Math.toIntExact(spuWorkTableFacade.countAuditing(SpuWorkTableRpcQuery.of(accountId)));
    }
}
