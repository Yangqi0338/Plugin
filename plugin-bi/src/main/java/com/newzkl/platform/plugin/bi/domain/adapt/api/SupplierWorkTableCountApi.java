package com.newzkl.platform.plugin.bi.domain.adapt.api;

/**
 * 供应商待审核工单计数出站端口
 *
 * <p>待审核工单事实表在 plugin-audit, 由基础设施层直查其工单仓储</p>
 */
public interface SupplierWorkTableCountApi {

    /**
     * 供应商待审核工单数
     *
     * @param accountId 非空供应商账号(工单申请人)
     * @return 审核状态为待审核(AUDITING)的存量工单数
     */
    int countPendingWorkOrder(Long accountId);
}
