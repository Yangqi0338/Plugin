package com.newzkl.platform.plugin.audit.domain;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;

/**
 * 保证金流水领域服务
 *
 * <p>保证金审核第二线内联落地: 建单 / 查 / 审核态流转。保证金账户充值与供应商配置读取经
 * finance {@code PurseFacade} 跨域调用, 供应商主数据回写由 controller 编排层负责</p>
 *
 * @author KC
 */
public interface PromiseFlowDomain {

    /**
     * 提交保证金流水单
     *
     * <p>供应商填金额 + 上传凭证提交。读供应商全局配置决定是否跳过审核: 跳过则建单即通过并直接充值;
     * 否则建单为待审核。返回落库后的流水单 (含主键与最终审核态) 供编排层据审核态分派供应商主数据回写。
     * 若该账号已有待缴/被拒 (CUSTOM/FAIL) 单, 复用该行更新为本次提交内容 (含清空历史拒绝原因),
     * 不新增第二行</p>
     *
     * @param promiseFlow 保证金流水
     * @return 落库后的保证金流水
     */
    PromiseFlow submitPromiseFlow(PromiseFlow promiseFlow);

    /**
     * 预建保证金待缴流水单
     *
     * <p>供应商资质审核通过后调用: 按应付保证金金额建一条 {@code auditState=CUSTOM}、
     * {@code promisePayType=PENDING}、无支付方式/凭证的待缴单, 供供应商后续提交时复用。
     * 幂等: 同账号已有待缴单直接返回该单, 不重复插入; 应付额未配置 (&le;0) 时返回 null, 不建单。</p>
     *
     * @param accountId 供应商账号ID
     * @param amount    应付保证金金额
     * @return 待缴流水单 (新建或已存在), 应付额未配置时为 null
     */
    PromiseFlow createPendingFlow(Long accountId, Money amount);

    /**
     * 保证金流水分页
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<PromiseFlow> promiseFlowPage(PromiseFlowQuery query);

    /**
     * 保证金流水详情
     *
     * @param promiseFlowId 流水单主键
     * @return 保证金流水
     */
    PromiseFlow promiseFlow(Long promiseFlowId);

    /**
     * 按账号查当前待缴流水单 (CUSTOM)
     *
     * <p>供应商端"待缴"展示用: 审核通过后平台预建、供应商尚未提交的流水行。</p>
     *
     * @param accountId 供应商账号ID
     * @return 待缴流水单, 无则 null
     */
    PromiseFlow pendingFlow(Long accountId);

    /**
     * 按账号查最新一条保证金流水 (含拒绝原因)
     *
     * <p>供应商端展示最近一次缴费状态: CUSTOM=待缴、FAIL=被拒待重提 (带 {@code auditRefuseReason})、
     * AUDITING=审核中、SUCCESS=已缴。</p>
     *
     * @param accountId 供应商账号ID
     * @return 最新流水单, 无则 null
     */
    PromiseFlow latestFlow(Long accountId);

    /**
     * 保证金审核通过
     *
     * <p>置流水单审核态为通过并给供应商保证金账户充值。仅待审核单可通过, 防越态/重复入账。
     * 返回充值金额供编排层回写供应商主数据</p>
     *
     * @param promiseFlowId 流水单主键
     * @return 实缴保证金金额
     */
    Money promisePass(Long promiseFlowId);

    /**
     * 保证金审核拒绝
     *
     * <p>置流水单审核态为未通过并记录拒绝原因。仅待审核单可拒绝</p>
     *
     * @param promiseFlowId 流水单主键
     * @param refuseReason  拒绝原因
     */
    void promiseRefuse(Long promiseFlowId, String refuseReason);
}
