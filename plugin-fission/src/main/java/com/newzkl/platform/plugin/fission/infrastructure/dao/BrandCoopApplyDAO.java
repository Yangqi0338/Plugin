package com.newzkl.platform.plugin.fission.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.infrastructure.entity.BrandCoopApplyDO;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 品牌共建申请 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface BrandCoopApplyDAO extends BaseMapper<BrandCoopApplyDO> {

    /**
     * 构建品牌共建申请查询条件
     *
     * <p>商家名称/拟共建品牌走模糊匹配, 申请编号/账号/类目/审核态走精确匹配,
     * 默认按创建时间倒序 (最新申请在前)</p>
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<BrandCoopApplyDO> getLw(BrandCoopApplyQuery query) {
        BaseLambdaQueryWrapper<BrandCoopApplyDO> lw = new BaseLambdaQueryWrapper<BrandCoopApplyDO>()
                .notEmptyEq(BrandCoopApplyDO::getApplyNo, query.getApplyNo())
                .notEmptyEq(BrandCoopApplyDO::getAccountId, query.getAccountId())
                .notEmptyLike(BrandCoopApplyDO::getMerchantName, query.getMerchantName())
                .notEmptyLike(BrandCoopApplyDO::getBrandName, query.getBrandName())
                .notEmptyEq(BrandCoopApplyDO::getBrandCategory, query.getBrandCategory())
                .notEmptyEq(BrandCoopApplyDO::getAuditState, query.getAuditState())
                .notEmptyIn(BrandCoopApplyDO::getAuditState, query.getAuditStateList())
                .betweenDate(BrandCoopApplyDO::getCreateTime, query.getCreateTime());
        lw.orderBy(query);
        return lw;
    }

    /**
     * 统计账号下待审核的申请数
     *
     * <p>提交约束用: 存在待审核 (AUDITING) 申请即不允许再次提交,
     * 被拒 (FAIL) 与已通过 (SUCCESS) 不阻断重新申请</p>
     *
     * @param accountId 供应商账号ID
     * @return 待审核申请数
     */
    default long countAuditing(Long accountId) {
        return this.selectCount(new BaseLambdaQueryWrapper<BrandCoopApplyDO>()
                .eq(BrandCoopApplyDO::getAccountId, accountId)
                .eq(BrandCoopApplyDO::getAuditState, AuditEnum.State.AUDITING));
    }
}
