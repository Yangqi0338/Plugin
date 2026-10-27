package com.newzkl.platform.plugin.audit.application;

import com.newzkl.platform.plugin.audit.action.cmd.PromiseFlowSubmitCommand;
import com.newzkl.platform.plugin.audit.model.res.PromisePendingRes;

/**
 * 保证金审核应用服务
 *
 * <p>保证金审核写端点的编排入口: 串联本域 {@code PromiseFlowDomain} (流水单 + finance 充值)
 * 与 biz-account {@code SupplierClientDomain} (供应商主数据回写), 全链在应用服务层编排。
 * 建单/审核态守卫在 {@code PromiseFlowDomain} 内 (仅待审核单可通过/拒绝), 越态抛错即不会
 * 触达供应商主数据回写</p>
 *
 * @author KC
 */
public interface PromiseAuditService {

    /**
     * 供应商提交保证金流水单
     *
     * <p>供应商填金额 + 上传支付凭证提交, 非审核动作。accountId 取登录态, 不信前端。
     * 读供应商全局配置决定是否跳过审核: 跳过则建单即通过并直接充值, 供应商主数据一并置保证金已缴;
     * 否则建单为待审核, 供应商主数据置保证金审核中</p>
     *
     * @param command 保证金流水提交命令
     * @return 保证金流水单主键
     */
    Long submit(PromiseFlowSubmitCommand command);

    /**
     * 供应商资质审核通过 + 预建保证金待缴单
     *
     * <p>跨域编排: 先置供应商主数据审核通过 (account, 写企业名/行业/入驻时间/已入驻态),
     * 再读应付保证金金额并由 audit 域预建「保证金待缴」流水单, 供应商后续
     * {@link #submit} 时复用该单。统一保证主数据与待缴单一致; 应付额未配置时跳过待缴单,
     * 不影响审核通过本身</p>
     *
     * @param accountId 供应商账号ID
     */
    void supplierAuditPass(Long accountId);

    /**
     * 保证金审核通过
     *
     * <p>跨域编排: 先取流水单拿供应商ID, 置流水单通过并给保证金账户充值 (finance),
     * 回写供应商主数据 (account, 置已入驻/保证金已缴/写实缴金额)。统一保证跨域一致</p>
     *
     * @param promiseFlowId 保证金流水单主键
     */
    void pass(Long promiseFlowId);

    /**
     * 保证金审核拒绝
     *
     * <p>跨域编排: 置流水单未通过并记拒绝原因 (finance), 回写供应商保证金审核态为未通过 (account)</p>
     *
     * @param promiseFlowId 保证金流水单主键
     * @param reason        拒绝原因
     */
    void refuse(Long promiseFlowId, String reason);

    /**
     * 供应商端查询保证金待缴信息 (9308)
     *
     * <p>返回应付保证金 (supplier 主数据) + 当前待缴单 (CUSTOM) + 最新一条流水
     * (被拒时含拒绝原因), 供供应商端"待缴/缴费记录"卡片展示。accountId 由控制层取登录态传入</p>
     *
     * @param accountId 供应商账号ID
     * @return 待缴信息
     */
    PromisePendingRes pending(Long accountId);
}
