package com.newzkl.platform.plugin.audit.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.audit.infrastructure.dao.PromiseFlowDAO;
import com.newzkl.platform.plugin.audit.infrastructure.entity.PromiseFlowDO;
import com.newzkl.platform.plugin.audit.model.dto.PromiseFlow;
import com.newzkl.platform.plugin.audit.model.query.PromiseFlowQuery;
import com.newzkl.platform.plugin.audit.domain.adapt.repository.PromiseFlowRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 保证金流水仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class PromiseFlowRepositoryImpl extends RepositorySupport implements PromiseFlowRepository {

    private final PromiseFlowDAO promiseFlowDAO;

    @Override
    public Long promiseFlowSave(PromiseFlow promiseFlow) {
        PromiseFlowDO promiseFlowDO = TransferUtils.transfer(promiseFlow, PromiseFlowDO.class);
        promiseFlowDAO.insert(promiseFlowDO);
        return promiseFlowDO.getId();
    }

    @Override
    public int promiseFlowEdit(PromiseFlow promiseFlow) {
        return promiseFlowDAO.updateById(TransferUtils.transfer(promiseFlow, PromiseFlowDO.class));
    }

    @Override
    public int promiseFlowResubmit(PromiseFlow promiseFlow) {
        return promiseFlowDAO.resubmit(TransferUtils.transfer(promiseFlow, PromiseFlowDO.class));
    }

    @Override
    public Page<PromiseFlow> promiseFlowPage(PromiseFlowQuery query) {
        Page<PromiseFlowDO> page = promiseFlowDAO.selectPage(RepositorySupport.page(query), promiseFlowDAO.getLw(query));
        return TransferUtils.transferPage(page, PromiseFlow.class);
    }

    @Override
    public PromiseFlow promiseFlow(Long promiseFlowId) {
        return TransferUtils.transfer(promiseFlowDAO.selectById(promiseFlowId), PromiseFlow.class);
    }

    @Override
    public PromiseFlow pendingPromiseFlow(Long accountId) {
        return TransferUtils.transfer(promiseFlowDAO.pendingFlow(accountId), PromiseFlow.class);
    }

    @Override
    public PromiseFlow reusablePromiseFlow(Long accountId) {
        return TransferUtils.transfer(promiseFlowDAO.reusableFlow(accountId), PromiseFlow.class);
    }

    @Override
    public PromiseFlow latestPromiseFlow(Long accountId) {
        return TransferUtils.transfer(promiseFlowDAO.latestFlow(accountId), PromiseFlow.class);
    }
}
