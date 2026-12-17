package com.newzkl.platform.plugin.activity.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.math.BigDecimal;

/**
 * CCI 分佣记录 (一行一代)
 *
 * <p>订单支付完成后按邀请树向上追 4 代生成, 冗余比例/金额/代际/报单人/订单 id 便于追溯;
 * 幂等键 = orderNo+generation (唯一索引); 入账走 biz-finance 通用动账链路</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_order_generation", type = IndexTypeEnum.UNIQUE, fields = {"orderNo", "generation", "delFlag"}),
})
public class CciCommissionRecordDO extends BaseDO {

    /**
     * 分佣记录编号
     * @ext @BusinessCode 自动取号, 前缀 CCR
     */
    @BusinessCode(BusinessType.CCI_COMMISSION_RECORD)
    private String recordNo;

    /**
     * 订单ID
     */
    @Index
    private Long orderId;

    /**
     * 订单编号
     */
    @Index
    private String orderNo;

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 受益账号ID
     * @ext 该代际分佣的入账账户
     */
    @Index
    private Long benefitAccountId;

    /**
     * 报单人账号ID
     */
    private Long reporterAccountId;

    /**
     * 代际
     * @ext 0=报单人本人, 1-4=邀请树向上 1-4 代
     */
    private Integer generation;

    /**
     * 奖项名称
     */
    private String awardName;

    /**
     * 佣金奖励值
     * @ext 冗余发放时活动配置, 余额奖励按 commissionUnit 折算: PERCENT 时为比例数, FIXED 时为金额
     */
    @ColumnType("decimal(10,2)")
    private BigDecimal commissionRate;

    /**
     * 佣金奖励单位
     * @ext PERCENT=百分比, FIXED=固定值
     */
    private CciActivityEnum.AwardUnit commissionUnit;

    /**
     * 余额奖励金额
     */
    private Money balanceAmount;

    /**
     * CCI 奖励个数
     */
    private Money cciAmount;

    /**
     * CCI 奖励单位
     * @ext FIXED=固定值, PERCENT=百分比
     */
    private CciActivityEnum.AwardUnit cciUnit;

    /**
     * 入账状态
     */
    @Index
    private CciActivityEnum.CommissionState state;

    /**
     * 备注
     */
    private String remark;
}
