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
     * 复用保证金流水行重新提交 (9307)
     *
     * <p>待缴单被拒后再次提交: 同一行更新金额/保证金类型/支付方式/凭证/审核态, 同时把
     * {@code auditRefuseReason} 置 null。用显式 UPDATE 而非 {@code promiseFlowEdit},
     * 因 {@code updateById} 会忽略 null, 历史拒绝原因清不掉。</p>
     *
     * @param promiseFlow 待更新的保证金流水 (必须含 id)
     * @return 影响行数
     */
    int promiseFlowResubmit(PromiseFlow promiseFlow);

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

    /**
     * 按账号查可复用的保证金流水行 (CUSTOM 待缴 或 FAIL 被拒后待重提)
     *
     * <p>9307: 待缴单被拒后再次提交复用同一行, 故复用口径放宽到「最近一条 CUSTOM/FAIL 单」。
     * 已通过 (SUCCESS) / 待审核 (AUDITING) 均不复用。</p>
     *
     * @param accountId 账号ID
     * @return 可复用流水单, 无则 null
     */
    PromiseFlow reusablePromiseFlow(Long accountId);

    /**
     * 按账号查最新一条保证金流水 (含拒绝原因)
     *
     * <p>供应商端"待缴/最近流水"展示用: CUSTOM=待缴、FAIL=被拒待重提、AUDITING=审核中、SUCCESS=已缴。</p>
     *
     * @param accountId 账号ID
     * @return 最新流水单, 无则 null
     */
    PromiseFlow latestPromiseFlow(Long accountId);
}
