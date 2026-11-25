package com.newzkl.platform.plugin.fission.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.fission.domain.adapt.repository.ScfFinanceApplyRepository;
import com.newzkl.platform.plugin.fission.infrastructure.dao.ScfFinanceApplyDAO;
import com.newzkl.platform.plugin.fission.infrastructure.dao.ScfFinanceQuotaDAO;
import com.newzkl.platform.plugin.fission.infrastructure.entity.ScfFinanceApplyDO;
import com.newzkl.platform.plugin.fission.infrastructure.entity.ScfFinanceQuotaDO;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceQuota;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 供应链金融申请仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class ScfFinanceApplyRepositoryImpl extends RepositorySupport implements ScfFinanceApplyRepository {

    private final ScfFinanceApplyDAO scfFinanceApplyDAO;
    private final ScfFinanceQuotaDAO scfFinanceQuotaDAO;

    @Override
    public Long applySave(ScfFinanceApply apply) {
        ScfFinanceApplyDO scfFinanceApplyDO = TransferUtils.transfer(apply, ScfFinanceApplyDO.class);
        scfFinanceApplyDAO.insert(scfFinanceApplyDO);
        return scfFinanceApplyDO.getId();
    }

    @Override
    public int applyEdit(ScfFinanceApply apply) {
        return scfFinanceApplyDAO.updateById(TransferUtils.transfer(apply, ScfFinanceApplyDO.class));
    }

    @Override
    public Page<ScfFinanceApply> applyPage(ScfFinanceApplyQuery query) {
        Page<ScfFinanceApplyDO> page = scfFinanceApplyDAO.selectPage(RepositorySupport.page(query), scfFinanceApplyDAO.getLw(query));
        return TransferUtils.transferPage(page, ScfFinanceApply.class);
    }

    @Override
    public ScfFinanceApply apply(Long applyId) {
        return TransferUtils.transfer(scfFinanceApplyDAO.selectById(applyId), ScfFinanceApply.class);
    }

    @Override
    public boolean existsAuditing(ScfFinanceTypeEnum financeType, Long accountId) {
        return scfFinanceApplyDAO.countAuditing(financeType, accountId) > 0;
    }

    @Override
    public ScfFinanceApply latestApply(Long accountId, ScfFinanceTypeEnum financeType) {
        return TransferUtils.transfer(scfFinanceApplyDAO.latestApply(accountId, financeType), ScfFinanceApply.class);
    }

    @Override
    public ScfFinanceQuota quota(Long accountId, ScfFinanceTypeEnum financeType) {
        return TransferUtils.transfer(scfFinanceQuotaDAO.selectByType(accountId, financeType), ScfFinanceQuota.class);
    }

    @Override
    public void quotaSave(ScfFinanceQuota quota) {
        scfFinanceQuotaDAO.insert(TransferUtils.transfer(quota, ScfFinanceQuotaDO.class));
    }
}
