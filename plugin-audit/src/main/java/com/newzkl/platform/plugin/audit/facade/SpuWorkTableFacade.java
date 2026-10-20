package com.newzkl.platform.plugin.audit.facade;

import com.newzkl.platform.plugin.audit.facade.model.SpuWorkTableRpcQuery;

/**
 * SPU 变更工单查询 facade
 *
 * <p>跨单元只读入口: 供其他模块按申请人账号统计待审核工单数, 不泄漏工单领域内部模型</p>
 */
public interface SpuWorkTableFacade {

    /**
     * 统计指定申请人账号的待审核工单数
     *
     * @param query 申请人账号查询条件
     * @return 审核状态为待审核(AUDITING)的工单数
     */
    long countAuditing(SpuWorkTableRpcQuery query);
}
