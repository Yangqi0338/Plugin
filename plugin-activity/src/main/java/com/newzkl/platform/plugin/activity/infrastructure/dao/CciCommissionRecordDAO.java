package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciCommissionRecordDO;
import com.newzkl.platform.plugin.activity.model.query.CciCommissionRecordQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * CCI 分佣记录 DAO
 *
 * @author noah
 */
@Mapper
public interface CciCommissionRecordDAO extends BaseMapper<CciCommissionRecordDO> {

    /**
     * 汇总待入账 (state=0) 记录的余额奖励合计
     *
     * @param accountId 受益账号ID, 空=全部用户
     * @return 余额奖励合计, 无行返回 0
     */
    Money sumPendingCommissionBalance(@Param("accountId") Long accountId);

    /**
     * 汇总待入账 (state=0) 记录的 CCI 奖励合计
     *
     * @param accountId 受益账号ID, 空=全部用户
     * @return CCI 奖励合计, 无行返回 0
     */
    Money sumPendingCommissionCci(@Param("accountId") Long accountId);

    /**
     * 构建分佣记录查询条件
     *
     * @param req 分佣记录查询
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciCommissionRecordDO> getLw(CciCommissionRecordQuery req) {
        BaseLambdaQueryWrapper<CciCommissionRecordDO> wrapper = new BaseLambdaQueryWrapper<>(CciCommissionRecordDO.class);
        wrapper.eq(req.getOrderNo() != null, CciCommissionRecordDO::getOrderNo, req.getOrderNo());
        wrapper.eq(req.getActivityId() != null, CciCommissionRecordDO::getActivityId, req.getActivityId());
        wrapper.eq(req.getBenefitAccountId() != null, CciCommissionRecordDO::getBenefitAccountId, req.getBenefitAccountId());
        wrapper.eq(req.getReporterAccountId() != null, CciCommissionRecordDO::getReporterAccountId, req.getReporterAccountId());
        wrapper.eq(req.getGeneration() != null, CciCommissionRecordDO::getGeneration, req.getGeneration());
        wrapper.eq(req.getState() != null, CciCommissionRecordDO::getState, req.getState());
        wrapper.orderByDesc(CciCommissionRecordDO::getId);
        wrapper.orderBy(req);
        return wrapper;
    }
}
