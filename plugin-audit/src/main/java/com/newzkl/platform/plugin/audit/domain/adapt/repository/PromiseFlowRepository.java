package com.newzkl.platform.plugin.audit.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;

/**
 * 保证金流水仓储
 *
 * @author KC
 */
public interface PromiseFlowRepository {

    /**
     * 保存保证金流水
     *
     * @param promiseFlow 保证金流水
     * @return 流水单主键
     */
    Long promiseFlowSave(PromiseFlow promiseFlow);

    /**
     * 更新保证金流水
     *
     * @param promiseFlow 保证金流水 (按 id 更新非空字段)
     * @return 影响行数
     */
    int promiseFlowEdit(PromiseFlow promiseFlow);

    /**
     * 分页查保证金流水
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<PromiseFlow> promiseFlowPage(PromiseFlowQuery query);

    /**
     * 按主键查保证金流水
     *
     * @param promiseFlowId 流水单主键
     * @return 保证金流水, 未命中返回 null
     */
    PromiseFlow promiseFlow(Long promiseFlowId);

    /**
     * 按账号查保证金待缴流水单
     *
     * <p>待缴单口径: {@code auditState=CUSTOM} 且未提交 (审核通过时由平台预建)。
     * 同账号正常至多一条, 历史脏数据兜底取最新一条。</p>
     *
     * @param accountId 账号ID
     * @return 待缴流水单, 无则 null
     */
    PromiseFlow pendingPromiseFlow(Long accountId);
}
