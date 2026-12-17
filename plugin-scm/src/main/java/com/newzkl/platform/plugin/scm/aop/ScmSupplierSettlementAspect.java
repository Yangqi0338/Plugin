package com.newzkl.platform.plugin.scm.aop;

import com.newzkl.platform.base.biz.account.facade.model.SupplierRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SCM 供应商订单结算配置查询
 *
 * @author KC
 */
@Aspect
@Component
@RequiredArgsConstructor
public class ScmSupplierSettlementAspect {

    private final PlatformGateway gateway;

    /**
     * 查询当前渠道供应商的订单结算配置
     *
     * @param query 供应商查询条件
     * @return 与供应商 ID 顺序一致的结算配置
     */
    @Around("execution(* com.newzkl.platform.base.biz.account.facade.SupplierFacade+.settlementConfigList(..)) && args(query)")
    public List<SettlementConfigOutVO> settlementConfigs(SupplierRpcQuery query) {
        if (query == null || query.getIdList() == null || query.getIdList().isEmpty()) {
            return List.of();
        }
        return gateway.settlementConfigs(query.getIdList());
    }
}
