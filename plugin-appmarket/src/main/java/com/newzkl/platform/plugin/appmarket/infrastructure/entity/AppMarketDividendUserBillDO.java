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
 * 应用市场分红人员明细
 *
 * <p>账单 × 账号唯一; 业绩与占比为预结算快照, 调整只重算实际金额</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "appmarket_dividend_user_bill", autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_bill_account", type = IndexTypeEnum.UNIQUE,
                fields = {"billId", "accountId", "delFlag"}),
        @TableIndex(name = "uk_record", type = IndexTypeEnum.UNIQUE,
                fields = {"recordNo", "delFlag"}),
        @TableIndex(name = "idx_bill_status", fields = {"billId", "status"})
})
public class AppMarketDividendUserBillDO extends BaseDO {

    /**
     * 账单ID
     */
    @ColumnNotNull
    private Long billId;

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
     * 业绩归属人账号
     */
    @ColumnNotNull
    private Long accountId;

    /**
     * 个人业绩
     */
    @ColumnDefault("0")
    private Money personalAmount;

    /**
     * 直推业绩
     */
    @ColumnDefault("0")
    private Money directAmount;

    /**
     * 团队业绩
     * @ext 个人业绩 + 直推业绩
     */
    @ColumnDefault("0")
    private Money teamAmount;

    /**
     * 业绩占比
     * @ext 小数口径, 加权为团队业绩占月总销售业绩比例, 平分为 1 / 人数
     */
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 12, decimalLength = 8)
    private BigDecimal shareRatio;

    /**
     * 预结算金额
     */
    @ColumnDefault("0")
    private Money preSettleAmount;

    /**
     * 实际结算金额
     * @ext 调整或结算时按快照权重回填
     */
    private Money actualSettleAmount;

    /**
     * 幂等记录号
     * @ext 换算与钱包入账业务单号
     */
    @ColumnNotNull
    @ColumnType(length = 128)
    private String recordNo;

    /**
     * CCI 换算数量
     * @ext 分定点存储, 换算后落库, 重试复用
     */
    private Money cciQuantity;

    /**
     * CCI 换算单价
     * @ext 元/CCI, 8 位小数
     */
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal cciUnitPrice;

    /**
     * 发放状态
     */
    @ColumnNotNull
    private AppMarketEnum.PlanStatus status;

    /**
     * 实际发放时间
     */
    private LocalDateTime issuedTime;
}
