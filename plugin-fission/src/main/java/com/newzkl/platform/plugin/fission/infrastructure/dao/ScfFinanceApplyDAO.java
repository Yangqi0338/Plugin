package com.newzkl.platform.plugin.fission.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.plugin.fission.infrastructure.entity.ScfFinanceApplyDO;
import com.newzkl.platform.plugin.fission.model.enums.ScfFinanceTypeEnum;
import com.newzkl.platform.plugin.fission.model.query.ScfFinanceApplyQuery;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 供应链金融申请 DAO
 *
 * @author noah
 */
@Mapper
@Repository
public interface ScfFinanceApplyDAO extends BaseMapper<ScfFinanceApplyDO> {

    /**
     * 构建供应链金融申请查询条件
     *
     * <p>商家名称走模糊匹配, 申请编号/账号/产品类型/审核态走精确匹配,
     * 默认按创建时间倒序 (最新申请在前)</p>
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<ScfFinanceApplyDO> getLw(ScfFinanceApplyQuery query) {
        BaseLambdaQueryWrapper<ScfFinanceApplyDO> lw = new BaseLambdaQueryWrapper<ScfFinanceApplyDO>()
                .notEmptyEq(ScfFinanceApplyDO::getApplyNo, query.getApplyNo())
                .notEmptyEq(ScfFinanceApplyDO::getAccountId, query.getAccountId())
                .notEmptyLike(ScfFinanceApplyDO::getMerchantName, query.getMerchantName())
                .notEmptyEq(ScfFinanceApplyDO::getFinanceType, query.getFinanceType())
                .notEmptyEq(ScfFinanceApplyDO::getAuditState, query.getAuditState())
                .notEmptyIn(ScfFinanceApplyDO::getAuditState, query.getAuditStateList())
                .betweenDate(ScfFinanceApplyDO::getCreateTime, query.getCreateTime());
        lw.orderBy(query);
        return lw;
    }

    /**
     * 统计账号下指定产品类型的待审核申请数
     *
     * <p>提交约束用: 同一产品类型存在待审核 (AUDITING) 申请即不允许再次提交,
     * 不同产品类型互不影响; 被拒 (FAIL) 与已通过 (SUCCESS) 不阻断重新申请</p>
     *
     * @param financeType 金融产品类型
     * @param accountId   供应商账号ID
     * @return 待审核申请数
     */
    default long countAuditing(ScfFinanceTypeEnum financeType, Long accountId) {
        return this.selectCount(new BaseLambdaQueryWrapper<ScfFinanceApplyDO>()
                .eq(ScfFinanceApplyDO::getFinanceType, financeType)
                .eq(ScfFinanceApplyDO::getAccountId, accountId)
                .eq(ScfFinanceApplyDO::getAuditState, AuditEnum.State.AUDITING));
    }

    /**
     * 按账号与产品类型查最新一次申请
     *
     * <p>申请情况查询用: 同类型驳回重提落多行, 取创建时间最新一行,
     * 同刻并列按主键倒序兜底</p>
     *
     * @param accountId   供应商账号ID
     * @param financeType 金融产品类型
     * @return 最新申请单, 无则 null
     */
    default ScfFinanceApplyDO latestApply(Long accountId, ScfFinanceTypeEnum financeType) {
        return this.selectOne(new BaseLambdaQueryWrapper<ScfFinanceApplyDO>()
                .eq(ScfFinanceApplyDO::getAccountId, accountId)
                .eq(ScfFinanceApplyDO::getFinanceType, financeType)
                .orderByDesc(ScfFinanceApplyDO::getCreateTime)
                .orderByDesc(ScfFinanceApplyDO::getId)
                .last("limit 1"));
    }
}
