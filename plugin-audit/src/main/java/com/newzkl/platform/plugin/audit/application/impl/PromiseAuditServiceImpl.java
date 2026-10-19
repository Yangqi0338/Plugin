package com.newzkl.platform.plugin.audit.application.impl;

import com.newzkl.platform.base.biz.account.domain.service.SupplierClientDomain;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.audit.action.cmd.PromiseFlowSubmitCommand;
import com.newzkl.platform.plugin.audit.application.PromiseAuditService;
import com.newzkl.platform.plugin.audit.domain.PromiseFlowDomain;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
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
        PromiseFlow promiseFlow = TransferUtils.transfer(command, PromiseFlow::new);
        promiseFlow.setAccountId(SecurityUtils.getAccountId());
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
        supplierClientDomain.promisePayAuditFail(flow.getAccountId(), reason);
    }
}
