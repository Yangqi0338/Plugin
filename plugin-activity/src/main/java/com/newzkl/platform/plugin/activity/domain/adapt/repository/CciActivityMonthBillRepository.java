package com.newzkl.platform.plugin.activity.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityMonthBillDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityMonthBillQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 活动月账单仓储
 *
 * @author noah
 */
public interface CciActivityMonthBillRepository {

    /**
     * 按结算周期与活动类型查账单
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @return 账单数据, 无则 null
     */
    CciActivityMonthBillDTO byMonthAndType(String billMonth, CciActivityEnum.ActivityType activityType);

    /**
     * 按主键查账单
     *
     * @param id 账单ID
     * @return 账单数据, 无则 null
     */
    CciActivityMonthBillDTO byId(Long id);

    /**
     * 支付绑定增量累加 upsert (行不存在首建即累加, 存在则累加增量; 已结算行不累加)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @param orderDelta 订单数增量
     * @param goodsDelta 商品数增量
     * @param userDelta 人数增量
     * @param revenueDelta 项目月营收增量
     * @param salesDelta 销售总业绩增量 (个人业绩 + 直推业绩)
     * @return 影响行数 (1 = 首建, 2 = 命中累加)
     */
    int accumulateBindDelta(String billMonth, CciActivityEnum.ActivityType activityType,
                            int orderDelta, int goodsDelta, int userDelta, Money revenueDelta, Money salesDelta);

    /**
     * 重刷汇总列 (订单数/商品数/人数/项目月营收; 仅待结算行, 已结算行不动)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @param settleOrderCount 结算订单数
     * @param settleGoodsCount 结算商品数
     * @param settleUserCount 结算人数
     * @param projectRevenue 项目月营收
     * @return 更新行数
     */
    int refreshAggregation(String billMonth, CciActivityEnum.ActivityType activityType, Integer settleOrderCount,
                           Integer settleGoodsCount, Integer settleUserCount, Money projectRevenue);

    /**
     * 回填销售总业绩与预结算分红 (任务回填/当月刷新, 仅待结算行)
     *
     * <p>分红比例不落库: 未结算账单按当前配置实时取, 结算时才落快照 (markSettled)</p>
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @param preSettleDividend 预结算分红
     * @param totalSalesAmount 销售总业绩 (Σ各团队业绩, 团队业绩占比分母)
     * @return 更新行数
     */
    int fillDividend(String billMonth, CciActivityEnum.ActivityType activityType,
                     Money preSettleDividend, Money totalSalesAmount);

    /**
     * 标记账单已结算 (回填分红比例快照/调整项目月营收/实际结算分红/结算时间; 仅待结算行, 并发重复结算失效)
     *
     * @param billMonth 结算周期 (yyyy-MM)
     * @param activityType 账单活动类型
     * @param dividendRatio 分红比例快照 (结算时点配置)
     * @param adjustedRevenue 调整项目月营收 (调整后最终值)
     * @param actualSettleDividend 实际结算分红
     * @param settleTime 结算时间
     * @return 更新行数 (0 = 账单非待结算)
     */
    int markSettled(String billMonth, CciActivityEnum.ActivityType activityType, BigDecimal dividendRatio,
                    Money adjustedRevenue, Money actualSettleDividend, LocalDateTime settleTime);

    /**
     * 账单分页 (billMonth 倒序)
     *
     * @param query 账单查询
     * @return 账单分页
     */
    Page<CciActivityMonthBillDTO> pageBill(CciActivityMonthBillQuery query);
}
