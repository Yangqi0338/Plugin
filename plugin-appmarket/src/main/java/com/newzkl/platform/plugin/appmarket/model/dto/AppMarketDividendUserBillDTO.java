package com.newzkl.platform.plugin.appmarket.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 应用市场分红人员明细
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendUserBillDTO extends BaseDTO {

    /**
     * 账单ID
     */
    private Long billId;

    /**
     * 应用类型
     */
    private AppMarketEnum.AppType appType;

    /**
     * 结算周期
     */
    private String billMonth;

    /**
     * 业绩归属人账号
     */
    private Long accountId;

    /**
     * 个人业绩
     */
    private Money personalAmount;

    /**
     * 直推业绩
     */
    private Money directAmount;

    /**
     * 团队业绩
     */
    private Money teamAmount;

    /**
     * 业绩占比
     */
    private BigDecimal shareRatio;

    /**
     * 预结算金额
     */
    private Money preSettleAmount;

    /**
     * 实际结算金额
     */
    private Money actualSettleAmount;

    /**
     * 幂等记录号
     */
    private String recordNo;

    /**
     * CCI 换算数量
     */
    private Money cciQuantity;

    /**
     * CCI 换算单价
     */
    private BigDecimal cciUnitPrice;

    /**
     * 发放状态
     */
    private AppMarketEnum.PlanStatus status;

    /**
     * 实际发放时间
     */
    private LocalDateTime issuedTime;
}
