package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 活动月账单数据
 *
 * <p>全部 CCI 活动订单按月汇总的全局单账单 (一月一行): 订单支付事件实时累加待结算行,
 * 月度任务回填分红参数与个人结算依据, 运营触发结算后回填调整与实际分红</p>
 *
 * @author noah
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciActivityMonthBillDTO extends BaseDTO {

    /**
     * 结算周期
     * @ext 格式 yyyy-MM (如 2026-11), 一月一活动类型一行
     */
    private String billMonth;

    /**
     * 账单活动类型
     * @ext 1=CCI分销 (CciActivityEnum.ActivityType), 与结算周期组成联合唯一索引
     */
    private CciActivityEnum.ActivityType activityType;

    /**
     * 结算订单数
     */
    private Integer settleOrderCount;

    /**
     * 结算商品数
     * @ext 结算周期内订单关联表 spu_id 去重口径
     */
    private Integer settleGoodsCount;

    /**
     * 结算人数
     * @ext 结算周期内订单关联表 reporter_account_id 去重口径
     */
    private Integer settleUserCount;

    /**
     * 销售总业绩
     * @ext = Σ各团队业绩 (个人业绩+直推业绩合计), 团队业绩占比的分母, 月度任务回填
     */
    private Money totalSalesAmount;

    /**
     * 项目月营收
     * @ext 结算周期内订单关联表 goods_amount 求和
     */
    private Money projectRevenue;

    /**
     * 分红比例
     * @ext 月度任务回填时的活动配置快照 (百分数, 如 5.00 表示 5%), 结算按此快照计算
     */
    private BigDecimal dividendRatio;

    /**
     * 预结算分红
     * @ext = 项目月营收 × 分红比例, 月度任务回填
     */
    private Money preSettleDividend;

    /**
     * 调整项目月营收
     * @ext 运营录入的调整后最终值 (非增量), 待结算为空
     */
    private Money adjustedRevenue;

    /**
     * 实际结算分红
     * @ext = 调整项目月营收 × 分红比例, 结算确认后回填
     */
    private Money actualSettleDividend;

    /**
     * 账单状态
     * @ext 待结算 (实时累加中) / 已结算 (资金已入账)
     */
    private CciActivityEnum.BillState state;

    /**
     * 结算时间
     */
    private LocalDateTime settleTime;
}
