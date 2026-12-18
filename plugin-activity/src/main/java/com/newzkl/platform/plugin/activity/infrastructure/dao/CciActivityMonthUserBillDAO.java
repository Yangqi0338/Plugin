package com.newzkl.platform.plugin.activity.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityMonthUserBillDO;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;
import org.apache.ibatis.annotations.Mapper;

/**
 * CCI 活动月账单个人结算 DAO
 *
 * @author noah
 */
@Mapper
public interface CciActivityMonthUserBillDAO extends BaseMapper<CciActivityMonthUserBillDO> {

    /**
     * 构建单结算周期查询条件
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> getLw(String billMonth) {
        BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityMonthUserBillDO.class);
        wrapper.eq(CciActivityMonthUserBillDO::getBillMonth, billMonth);
        return wrapper;
    }

    /**
     * 构建单结算周期单人查询条件
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param accountId 账号ID
     * @return 查询条件包装
     */
    default BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> getLw(String billMonth, Long accountId) {
        BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> wrapper = getLw(billMonth);
        wrapper.eq(CciActivityMonthUserBillDO::getAccountId, accountId);
        return wrapper;
    }

    /**
     * 构建人员明细分页查询条件
     *
     * <p>按结算单ID过滤 (个人结算行冗余 billId 关联月账单行)</p>
     *
     * @param query 人员明细查询
     * @return 查询条件包装 (团队业绩占比倒序)
     */
    default BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> getLw(CciBillUserQuery query) {
        BaseLambdaQueryWrapper<CciActivityMonthUserBillDO> wrapper = new BaseLambdaQueryWrapper<>(CciActivityMonthUserBillDO.class);
        wrapper.eq(CciActivityMonthUserBillDO::getBillId, query.getBillId());
        wrapper.eq(query.getAccountId() != null, CciActivityMonthUserBillDO::getAccountId, query.getAccountId());
        wrapper.orderByDesc(CciActivityMonthUserBillDO::getTeamRatio);
        wrapper.orderBy(query);
        return wrapper;
    }
}
