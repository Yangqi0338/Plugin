package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthUserBillDTO;
import com.newzkl.platform.plugin.activity.model.query.CciBillUserQuery;

import java.math.BigDecimal;
import java.util.List;

/**
 * CCI 活动月账单个人结算仓储
 *
 * @author noah
 */
public interface CciActivityMonthUserBillRepository {

    /**
     * 按结算周期查个人结算列表
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @return 个人结算列表, 无则空列表
     */
    List<CciActivityMonthUserBillDTO> listByBillMonth(String billMonth);

    /**
     * 按结算周期与账号查个人结算
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param accountId 账号ID
     * @return 个人结算数据, 无则 null
     */
    CciActivityMonthUserBillDTO byBillMonthAndAccountId(String billMonth, Long accountId);

    /**
     * 新建个人结算行
     *
     * @param dto 个人结算数据
     * @return 插入行数
     */
    int create(CciActivityMonthUserBillDTO dto);

    /**
     * 重算覆盖统计列 (业绩/占比/预结算CCI, 任务重跑幂等; 不动 actualSettleCci 与入账状态)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param accountId 账号ID
     * @param personalAmount 个人业绩
     * @param directAmount 直推业绩
     * @param teamAmount 团队业绩
     * @param teamRatio 团队业绩占比
     * @param preSettleCci 预结算CCI
     * @return 更新行数
     */
    int updateStat(String billMonth, Long accountId, Money personalAmount, Money directAmount,
                   Money teamAmount, BigDecimal teamRatio, Money preSettleCci);

    /**
     * 回填实际结算CCI并置待入账 (结算确认后逐人回填, 重试重写同值幂等)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param accountId 账号ID
     * @param actualSettleCci 实际结算CCI
     * @return 更新行数
     */
    int fillSettle(String billMonth, Long accountId, Money actualSettleCci);

    /**
     * 置已入账 (钱包入账成功后逐人标记, 入账失败留待入账由重试续跑)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param accountId 账号ID
     * @return 更新行数
     */
    int markEntered(String billMonth, Long accountId);

    /**
     * 人员明细分页 (团队业绩占比倒序)
     *
     * @param query 人员明细查询
     * @return 个人结算分页
     */
    Page<CciActivityMonthUserBillDTO> pageUser(CciBillUserQuery query);
}
