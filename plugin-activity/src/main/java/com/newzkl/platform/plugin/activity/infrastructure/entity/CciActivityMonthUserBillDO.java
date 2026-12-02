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

/**
 * CCI 活动月账单个人结算 (一人一月一行)
 *
 * <p>月度任务按结算周期 (自然月) 以下单人为 key 汇总的活动订单业绩与分红占比;
 * 幂等键 = (billMonth, accountId), 任务重跑按统计列重算覆盖;
 * 结算确认后回填实际结算 CCI, 入账状态随钱包入账流转</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_month_account", type = IndexTypeEnum.UNIQUE, fields = {"billMonth", "accountId", "delFlag"}),
})
public class CciActivityMonthUserBillDO extends BaseDO {

    /**
     * 月账单ID
     * @ext 关联 cci_activity_month_bill.id (同周期同活动类型的账单行), 逻辑外键不约束
     */
    private Long billId;

    /**
     * 结算周期
     * @ext 格式 yyyy-MM (如 2026-11)
     */
    private String billMonth;

    /**
     * 账号ID
     * @ext 下单人或其邀请链上的直接上级, 团队业绩归属人
     */
    private Long accountId;

    /**
     * 个人业绩
     * @ext 结算周期内本人下单的订单商品金额合计
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money personalAmount;

    /**
     * 直推业绩
     * @ext 结算周期内直接下级 (邀请树 depth=1 子节点) 下单的订单商品金额合计
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money directAmount;

    /**
     * 团队业绩
     * @ext = 个人业绩 + 直推业绩, 月总销售业绩的分项
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money teamAmount;

    /**
     * 团队业绩占比
     * @ext = 团队业绩 / 月总销售业绩, 存小数 (如 0.4375), 4 位精度
     */
    @ColumnType("decimal(7,4)")
    private BigDecimal teamRatio;

    /**
     * 预结算CCI
     * @ext = 项目月营收 × 分红比例 × 团队业绩占比, 月度任务回填
     */
    @ColumnDefault("0")
    @ColumnType("decimal(12,2)")
    private Money preSettleCci;

    /**
     * 实际结算CCI
     * @ext 结算确认后按占比重算回填, 待结算为空
     */
    @ColumnType("decimal(12,2)")
    private Money actualSettleCci;

    /**
     * 入账状态
     * @ext 复用分佣入账状态枚举: 结算确认后置待入账, 钱包入账成功置已入账
     */
    private CciActivityEnum.CommissionState entryState;
}
