package com.newzkl.platform.plugin.activity.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 活动月账单 (一月一活动类型一行)
 *
 * <p>CCI 活动订单按结算周期 (自然月) 汇总的全局单账单: 订单支付事件绑定后按增量累加
 * 待结算行 (订单数/商品数/人数/项目月营收, upsert 首建即累加); 月度任务重算回填汇总列
 * 与销售总业绩/分红比例/预结算分红; 运营触发结算后回填调整项目月营收 (调整后最终值) 与实际结算分红;
 * 幂等键 = billMonth + activityType (联合唯一索引)</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_month_activity", type = IndexTypeEnum.UNIQUE, fields = {"billMonth", "activityType", "delFlag"}),
})
public class CciActivityMonthBillDO extends BaseDO {

    /**
     * 结算周期
     * @ext 格式 yyyy-MM (如 2026-11)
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
    @ColumnDefault("0")
    private Integer settleOrderCount;

    /**
     * 结算商品数
     * @ext 结算周期内订单关联表 spu_id 去重口径
     */
    @ColumnDefault("0")
    private Integer settleGoodsCount;

    /**
     * 结算人数
     * @ext 结算周期内订单关联表 reporter_account_id 去重口径
     */
    @ColumnDefault("0")
    private Integer settleUserCount;

    /**
     * 销售总业绩
     * @ext = Σ各团队业绩 (个人业绩+直推业绩合计), 团队业绩占比的分母, 月度任务回填
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money totalSalesAmount;

    /**
     * 项目月营收
     * @ext 结算周期内订单关联表 goods_amount 求和
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money projectRevenue;

    /**
     * 分红比例
     * @ext 月度任务回填时的活动配置快照 (百分数), 结算按此快照计算
     */
    @ColumnType("decimal(7,2)")
    private BigDecimal dividendRatio;

    /**
     * 预结算分红
     * @ext = 项目月营收 × 分红比例, 月度任务回填
     */
    @ColumnType("decimal(12,2)")
    private Money preSettleDividend;

    /**
     * 调整项目月营收
     * @ext 运营录入的调整后最终值 (非增量), 待结算为空
     */
    @ColumnType("decimal(12,2)")
    private Money adjustedRevenue;

    /**
     * 实际结算分红
     * @ext = 调整项目月营收 × 分红比例, 结算确认后回填
     */
    @ColumnType("decimal(12,2)")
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
