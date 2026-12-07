package com.newzkl.platform.plugin.appmarket.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 应用市场分红账单
 *
 * <p>应用类型 × 结算周期唯一; 生成时快照分红参数, 调整与结算只读快照</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_dividend_bill", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_app_month", type = IndexTypeEnum.UNIQUE,
                fields = {"appType", "billMonth", "delFlag"}),
        @TableIndex(name = "idx_state_settle", fields = {"state", "settleTime"})
})
public class AppMarketDividendBillDO extends BaseDO {

    /**
     * 应用类型
     */
    @ColumnNotNull
    private AppMarketEnum.AppType appType;

    /**
     * 结算周期
     * @ext 格式 yyyy-MM
     */
    @ColumnNotNull
    @ColumnType(length = 7)
    private String billMonth;

    /**
     * 分红比例快照
     * @ext 百分数
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 8, decimalLength = 2)
    private BigDecimal dividendRatio;

    /**
     * 分红条件快照
     */
    @ColumnNotNull
    private AppMarketEnum.DividendCondition dividendCondition;

    /**
     * 分红奖励名称快照
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String dividendAwardName;

    /**
     * 项目月营收统计值
     */
    @ColumnDefault("0")
    private Money projectRevenue;

    /**
     * 调整后项目月营收
     * @ext 运营录入, 未调整为空
     */
    private Money adjustedRevenue;

    /**
     * 结算订单数
     * @ext 账单周期内应用类型支付成功的去重订单数
     */
    @ColumnDefault("0")
    private Integer settleOrderCount;

    /**
     * 结算商品数
     * @ext 账单周期内应用订单命中明细的商品 SPU 去重数
     */
    @ColumnDefault("0")
    private Integer settleGoodsCount;

    /**
     * 预结算分红池
     */
    @ColumnDefault("0")
    private Money preSettleDividend;

    /**
     * 实际结算分红池
     * @ext 结算或调整后回填
     */
    private Money actualSettleDividend;

    /**
     * 月总销售业绩
     * @ext 加权分红分母, 合伙人为 0
     */
    @ColumnDefault("0")
    private Money totalSalesAmount;

    /**
     * 参与人数
     */
    @ColumnDefault("0")
    private Integer participantCount;

    /**
     * 账单状态
     */
    @ColumnNotNull
    private AppMarketEnum.DividendBillState state;

    /**
     * 结算发起时间
     * @ext 首次结算动作落值, 用于兜底续发识别与结算发起后的禁改禁重建
     */
    private LocalDateTime settleTime;
}
