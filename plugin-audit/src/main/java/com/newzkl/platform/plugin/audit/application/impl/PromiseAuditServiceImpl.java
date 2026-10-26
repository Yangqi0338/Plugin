package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.account.domain.service.SupplierClientDomain;
import com.newzkl.platform.base.biz.account.model.dto.SupplierDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.PromiseFlowSubmitCommand;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import com.newzkl.platform.plugin.audit.domain.PromiseFlowDomain;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.res.PromisePendingRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 保证金审核应用服务实现
 *
 * @author KC
 */
@Service("auditPluginPromiseAuditService")
@RequiredArgsConstructor
public class PromiseAuditServiceImpl implements PromiseAuditService {

    private final PromiseFlowDomain promiseFlowDomain;
    private final SupplierClientDomain supplierClientDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(PromiseFlowSubmitCommand command) {
        Long accountId = SecurityUtils.getAccountId();
        // 充值前校验平台已配置保证金: 应付金额与缴纳配置缺一即视为未配置, 不允许提交流水
        SupplierDTO supplier = supplierClientDomain.supplierBase(accountId);
        Money shouldPromisePayAmount = supplier == null ? null : supplier.getShouldPromisePayAmount();
        ThrowsException.isTrue(supplier == null
                || supplier.getPromisePayConfig() == null
                || shouldPromisePayAmount == null
                || shouldPromisePayAmount.isNull()
                || !shouldPromisePayAmount.greaterThanZero(), BaseErrorCode.CUSTOM, "平台未配置保证金，暂不可充值");

        PromiseFlow promiseFlow = TransferUtils.transfer(command, PromiseFlow::new);
        promiseFlow.setAccountId(accountId);
        promiseFlow.setIdentity(SecurityUtils.getIdentity());
        PromiseFlow created = promiseFlowDomain.submitPromiseFlow(promiseFlow);
        if (AuditEnum.State.SUCCESS == created.getAuditState()) {
            supplierClientDomain.promisePayAuditSuccess(created.getAccountId(), created.getAmount());
        } else {
            supplierClientDomain.promisePaySubmitAudit(created.getAccountId());
        }
        return created.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void supplierAuditPass(Long accountId) {
        // 1. 先落 supplier 主数据: CAS 状态跃迁 AUDITING→NORMAL (含企业名/行业/入驻时间)
        supplierClientDomain.supplierAuditPass(accountId);
        // 2. 读应付保证金金额 (主数据 supplier 自有列, 无副数据查询)
        Money shouldPromisePayAmount = supplierClientDomain.supplierBase(accountId).getShouldPromisePayAmount();
        // 3. 预建待缴流水单, 供应商后续提交时复用; 应付额未配置时 domain 内部跳过
        promiseFlowDomain.createPendingFlow(accountId, shouldPromisePayAmount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long promiseFlowId) {
        PromiseFlow flow = promiseFlowDomain.promiseFlow(promiseFlowId);
        // 仅待审核单可通过 (domain 内守卫), 越态抛错即不会触达主数据回写
        Money amount = promiseFlowDomain.promisePass(promiseFlowId);
        supplierClientDomain.promisePayAuditSuccess(flow.getAccountId(), amount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuse(Long promiseFlowId, String reason) {
        PromiseFlow flow = promiseFlowDomain.promiseFlow(promiseFlowId);
        // 仅待审核单可拒绝 (domain 内守卫), 越态抛错即不会触达主数据回写
        promiseFlowDomain.promiseRefuse(promiseFlowId, reason);
        // 9309: 拒绝原因已落保证金流水单, 主数据只回写保证金审核态, 不写 supplier.auditRefuseReason
        supplierClientDomain.promisePayAuditFail(flow.getAccountId());
    }

    @Override
    public PromisePendingRes pending(Long accountId) {
        SupplierDTO supplier = supplierClientDomain.supplierBase(accountId);
        PromisePendingRes res = new PromisePendingRes();
        res.setAccountId(accountId);
        res.setShouldPromisePayAmount(supplier == null ? null : supplier.getShouldPromisePayAmount());
        res.setPendingFlow(promiseFlowDomain.pendingFlow(accountId));
        res.setLatestFlow(promiseFlowDomain.latestFlow(accountId));
        return res;
    }
}
