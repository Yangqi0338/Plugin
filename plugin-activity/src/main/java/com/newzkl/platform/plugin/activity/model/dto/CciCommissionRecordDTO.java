package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * CCI 分佣记录领域对象 (一行一代)
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CciCommissionRecordDTO extends BaseDTO {

    /**
     * 分佣记录编号
     * @ext @BusinessCode 自动取号, 前缀 CCR
     */
    private String recordNo;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 活动ID
     */
    private Long activityId;

    /**
     * 受益账号ID
     * @ext 该代际分佣的入账账户
     */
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
    private CciActivityEnum.CommissionState state;

    /**
     * 备注
     */
    private String remark;
}
