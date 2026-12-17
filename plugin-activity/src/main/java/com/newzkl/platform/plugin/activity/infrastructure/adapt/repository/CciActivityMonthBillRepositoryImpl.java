package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityMonthBillRepository;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityMonthBillDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityMonthBillDO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthBillDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 活动月账单仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityMonthBillRepositoryImpl extends RepositorySupport implements CciActivityMonthBillRepository {

    private final CciActivityMonthBillDAO cciActivityMonthBillDAO;

    @Override
    public CciActivityMonthBillDTO byMonthAndType(String billMonth, CciActivityEnum.ActivityType activityType) {
        return TransferUtils.transfer(cciActivityMonthBillDAO.selectOne(cciActivityMonthBillDAO.getLw(billMonth, activityType)), CciActivityMonthBillDTO.class);
    }

    @Override
    public CciActivityMonthBillDTO byId(Long id) {
        return TransferUtils.transfer(cciActivityMonthBillDAO.selectById(id), CciActivityMonthBillDTO.class);
    }

    @Override
    public int accumulateBindDelta(String billMonth, CciActivityEnum.ActivityType activityType,
                                   int orderDelta, int goodsDelta, int userDelta, Money revenueDelta, Money salesDelta) {
        // 注解 SQL 直传分值/枚举码, 绕开 Money typehandler 与 IEnum 映射的注解链路适配
        Long revenueDeltaCent = revenueDelta == null ? 0L : revenueDelta.getCent();
        Long salesDeltaCent = salesDelta == null ? 0L : salesDelta.getCent();
        return cciActivityMonthBillDAO.upsertAccumulate(SnowflakeGenerator.getSnowflakeId(), billMonth,
                activityType.getCode(), orderDelta, goodsDelta, userDelta, revenueDeltaCent, salesDeltaCent);
    }

    @Override
    public int refreshAggregation(String billMonth, CciActivityEnum.ActivityType activityType, Integer settleOrderCount,
                                  Integer settleGoodsCount, Integer settleUserCount, Money projectRevenue) {
        // 仅待结算行重刷 (已结算行资金口径冻结, 不随补偿事件漂移)
        LambdaUpdateWrapper<CciActivityMonthBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthBillDO>()
                .eq(CciActivityMonthBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthBillDO::getActivityType, activityType)
                .eq(CciActivityMonthBillDO::getState, CciActivityEnum.BillState.WAIT_SETTLE)
                .set(CciActivityMonthBillDO::getSettleOrderCount, settleOrderCount)
                .set(CciActivityMonthBillDO::getSettleGoodsCount, settleGoodsCount)
                .set(CciActivityMonthBillDO::getSettleUserCount, settleUserCount)
                .set(CciActivityMonthBillDO::getProjectRevenue, projectRevenue);
        return cciActivityMonthBillDAO.update(null, wrapper);
    }

    @Override
    public int fillDividend(String billMonth, CciActivityEnum.ActivityType activityType,
                            Money preSettleDividend, Money totalSalesAmount) {
        LambdaUpdateWrapper<CciActivityMonthBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthBillDO>()
                .eq(CciActivityMonthBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthBillDO::getActivityType, activityType)
                .eq(CciActivityMonthBillDO::getState, CciActivityEnum.BillState.WAIT_SETTLE)
                .set(CciActivityMonthBillDO::getPreSettleDividend, preSettleDividend)
                .set(CciActivityMonthBillDO::getTotalSalesAmount, totalSalesAmount);
        return cciActivityMonthBillDAO.update(null, wrapper);
    }

    @Override
    public int markSettled(String billMonth, CciActivityEnum.ActivityType activityType, BigDecimal dividendRatio,
                           Money adjustedRevenue, Money actualSettleDividend, LocalDateTime settleTime) {
        // 仅待结算行可流转已结算, 并发重复结算第二次更新 0 行
        LambdaUpdateWrapper<CciActivityMonthBillDO> wrapper = new LambdaUpdateWrapper<CciActivityMonthBillDO>()
                .eq(CciActivityMonthBillDO::getBillMonth, billMonth)
                .eq(CciActivityMonthBillDO::getActivityType, activityType)
                .eq(CciActivityMonthBillDO::getState, CciActivityEnum.BillState.WAIT_SETTLE)
                .set(CciActivityMonthBillDO::getDividendRatio, dividendRatio)
                .set(CciActivityMonthBillDO::getAdjustedRevenue, adjustedRevenue)
                .set(CciActivityMonthBillDO::getActualSettleDividend, actualSettleDividend)
                .set(CciActivityMonthBillDO::getState, CciActivityEnum.BillState.SETTLED)
                .set(CciActivityMonthBillDO::getSettleTime, settleTime);
        return cciActivityMonthBillDAO.update(null, wrapper);
    }

    @Override
    public Page<CciActivityMonthBillDTO> pageBill(CciActivityMonthBillQuery query) {
        Page<CciActivityMonthBillDO> page = cciActivityMonthBillDAO.selectPage(RepositorySupport.page(query), cciActivityMonthBillDAO.getLw(query));
        return TransferUtils.transferPage(page, CciActivityMonthBillDTO.class);
    }
}
