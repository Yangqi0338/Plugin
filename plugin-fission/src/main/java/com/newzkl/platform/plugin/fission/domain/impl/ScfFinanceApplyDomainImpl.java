package com.newzkl.platform.plugin.fission.domain.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.domain.ScfFinanceApplyDomain;
import com.newzkl.platform.plugin.fission.domain.adapt.repository.ScfFinanceApplyRepository;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceApply;
import com.newzkl.platform.plugin.fission.model.dto.ScfFinanceQuota;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusItem;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceApplyStatusRes;
import com.newzkl.platform.plugin.fission.model.res.ScfFinanceQuotaRes;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 供应链金融申请领域服务实现
 *
 * <p>供应链金融内联审核落地: 审核态直接落 scf_finance_apply 主数据。
 * 纯状态流转无跨域编排, 不引任何 biz facade; 提交/审核业务校验在本层收口</p>
 *
 * @author noah
 */
@Service("scfFinanceApplyDomain")
@RequiredArgsConstructor
public class ScfFinanceApplyDomainImpl implements ScfFinanceApplyDomain {

    private final ScfFinanceApplyRepository scfFinanceApplyRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitScfFinanceApply(ScfFinanceApply apply) {
        ThrowsException.isNull(apply.getAccountId(), BaseErrorCode.PARAM, "账号ID不能为空");
        ThrowsException.isNull(apply.getFinanceType(), BaseErrorCode.PARAM, "金融产品类型不能为空");
        // 提交约束: 同类型审核中不可再提交, 不同类型互不影响; 被拒/已通过不阻断, 重新申请落新行保留历史
        ThrowsException.isTrue(scfFinanceApplyRepository.existsAuditing(apply.getFinanceType(), apply.getAccountId()),
                BaseErrorCode.CUSTOM, "该产品已有待审核的申请，暂不可重复提交");
        // 申请编号由发号器 insert 自动填充, 此处置空防伪造
        apply.setApplyNo(null);
        apply.setAuditState(AuditEnum.State.AUDITING);
        return scfFinanceApplyRepository.applySave(apply);
    }

    @Override
    public Page<ScfFinanceApply> scfFinanceApplyPage(ScfFinanceApplyQuery query) {
        return scfFinanceApplyRepository.applyPage(query);
    }

    @Override
    public ScfFinanceApply scfFinanceApplyDetail(Long applyId) {
        ScfFinanceApply apply = scfFinanceApplyRepository.apply(applyId);
        ThrowsException.isNull(apply, BaseErrorCode.NODATA, "供应链金融申请不存在");
        return apply;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long applyId) {
        ScfFinanceApply current = scfFinanceApplyRepository.apply(applyId);
        ThrowsException.isNull(current, BaseErrorCode.NODATA, "供应链金融申请不存在");
        // 仅待审核单可通过, 防越态/重复审核
        ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        ScfFinanceApply edit = new ScfFinanceApply();
        edit.setId(applyId);
        edit.setAuditState(AuditEnum.State.SUCCESS);
        scfFinanceApplyRepository.applyEdit(edit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuse(Long applyId, String refuseReason) {
        ScfFinanceApply current = scfFinanceApplyRepository.apply(applyId);
        ThrowsException.isNull(current, BaseErrorCode.NODATA, "供应链金融申请不存在");
        // 仅待审核单可拒绝
        ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        ScfFinanceApply edit = new ScfFinanceApply();
        edit.setId(applyId);
        edit.setAuditState(AuditEnum.State.FAIL);
        edit.setAuditRefuseReason(refuseReason);
        scfFinanceApplyRepository.applyEdit(edit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScfFinanceQuotaRes scfFinanceQuota(Long accountId) {
        ScfFinanceQuotaRes res = new ScfFinanceQuotaRes();
        res.setAdvancePurchaseQuota(initOrGetQuota(accountId, ScfFinanceTypeEnum.ADVANCE_PURCHASE));
        res.setReceivableFinancingQuota(initOrGetQuota(accountId, ScfFinanceTypeEnum.RECEIVABLE_FINANCING));
        res.setTotalQuota(res.getAdvancePurchaseQuota() + res.getReceivableFinancingQuota());
        return res;
    }

    @Override
    public ScfFinanceApplyStatusRes scfFinanceApplyStatus(Long accountId) {
        ScfFinanceApplyStatusRes res = new ScfFinanceApplyStatusRes();
        res.setApplyStatuses(Arrays.stream(ScfFinanceTypeEnum.values())
                .map(financeType -> {
                    ScfFinanceApplyStatusItem item = new ScfFinanceApplyStatusItem();
                    item.setFinanceType(financeType);
                    ScfFinanceApply latest = scfFinanceApplyRepository.latestApply(accountId, financeType);
                    if (latest != null) {
                        item.setAuditState(latest.getAuditState());
                        item.setRefuseReason(latest.getAuditRefuseReason());
                        item.setApplyTime(latest.getCreateTime());
                    }
                    return item;
                })
                .toList());
        return res;
    }

    /**
     * 取单类型授信额度, 缺失则随机初始化 (30-100 万整数) 落库固化
     *
     * <p>并发首查由 (账号, 产品类型) 组合唯一索引兜底, 撞索引后改读已固化值,
     * 保证同一供应商同类型永远只有一个额度</p>
     *
     * @param accountId   供应商账号ID
     * @param financeType 金融产品类型
     * @return 授信额度 (万元, 整数)
     */
    private Integer initOrGetQuota(Long accountId, ScfFinanceTypeEnum financeType) {
        ScfFinanceQuota quota = scfFinanceApplyRepository.quota(accountId, financeType);
        if (quota != null) {
            return quota.getQuotaAmount();
        }
        ScfFinanceQuota init = new ScfFinanceQuota();
        init.setAccountId(accountId);
        init.setFinanceType(financeType);
        init.setQuotaAmount(ThreadLocalRandom.current().nextInt(30, 101));
        try {
            scfFinanceApplyRepository.quotaSave(init);
            return init.getQuotaAmount();
        } catch (DuplicateKeyException e) {
            ScfFinanceQuota saved = scfFinanceApplyRepository.quota(accountId, financeType);
            return saved == null ? init.getQuotaAmount() : saved.getQuotaAmount();
        }
    }
}
