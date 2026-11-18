package com.newzkl.platform.plugin.fission.domain.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.domain.BrandCoopApplyDomain;
import com.newzkl.platform.plugin.fission.domain.adapt.repository.BrandCoopApplyRepository;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApply;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApplyProduct;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 品牌共建申请领域服务实现
 *
 * <p>泽舟共建内联审核落地: 审核态直接落 brand_coop_apply 主数据。
 * 纯状态流转无跨域编排, 不引任何 biz facade; 提交/审核业务校验在本层收口</p>
 *
 * @author noah
 */
@Service("brandCoopApplyDomain")
@RequiredArgsConstructor
public class BrandCoopApplyDomainImpl implements BrandCoopApplyDomain {

    private final BrandCoopApplyRepository brandCoopApplyRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitBrandCoopApply(BrandCoopApply apply) {
        ThrowsException.isNull(apply.getAccountId(), BaseErrorCode.PARAM, "账号ID不能为空");
        // 提交约束: 审核中不可再提交; 被拒/已通过不阻断, 重新申请落新行保留历史
        ThrowsException.isTrue(brandCoopApplyRepository.existsAuditing(apply.getAccountId()),
                BaseErrorCode.CUSTOM, "已有待审核的共建申请，暂不可重复提交");
        // 申请编号由发号器 insert 自动填充, 此处置空防伪造
        apply.setApplyNo(null);
        apply.setAuditState(AuditEnum.State.AUDITING);
        Long applyId = brandCoopApplyRepository.applySave(apply);
        if (apply.getProductList() != null) {
            apply.getProductList().forEach(product -> product.setApplyId(applyId));
            brandCoopApplyRepository.productSave(apply.getProductList());
        }
        return applyId;
    }

    @Override
    public Page<BrandCoopApply> brandCoopApplyPage(BrandCoopApplyQuery query) {
        return brandCoopApplyRepository.applyPage(query);
    }

    @Override
    public BrandCoopApply brandCoopApplyDetail(Long applyId) {
        BrandCoopApply apply = brandCoopApplyRepository.apply(applyId);
        ThrowsException.isNull(apply, BaseErrorCode.NODATA, "共建申请不存在");
        List<BrandCoopApplyProduct> productList = brandCoopApplyRepository.productList(applyId);
        apply.setProductList(productList);
        return apply;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pass(Long applyId) {
        BrandCoopApply current = brandCoopApplyRepository.apply(applyId);
        ThrowsException.isNull(current, BaseErrorCode.NODATA, "共建申请不存在");
        // 仅待审核单可通过, 防越态/重复审核
        ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        BrandCoopApply edit = new BrandCoopApply();
        edit.setId(applyId);
        edit.setAuditState(AuditEnum.State.SUCCESS);
        brandCoopApplyRepository.applyEdit(edit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuse(Long applyId, String refuseReason) {
        BrandCoopApply current = brandCoopApplyRepository.apply(applyId);
        ThrowsException.isNull(current, BaseErrorCode.NODATA, "共建申请不存在");
        // 仅待审核单可拒绝
        ThrowsException.isTrue(current.getAuditState() != AuditEnum.State.AUDITING, SupplierErrorCode.AUDIT_STATE);
        BrandCoopApply edit = new BrandCoopApply();
        edit.setId(applyId);
        edit.setAuditState(AuditEnum.State.FAIL);
        edit.setAuditRefuseReason(refuseReason);
        brandCoopApplyRepository.applyEdit(edit);
    }
}
