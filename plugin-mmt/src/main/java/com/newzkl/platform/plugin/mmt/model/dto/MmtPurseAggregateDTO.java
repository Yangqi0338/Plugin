package com.newzkl.platform.plugin.mmt.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

/**
 * MMT 钱包科目聚合结果
 */
@Data
public class MmtPurseAggregateDTO {

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 当前余额合计
     */
    private Money amount;

    /**
     * 累计入账合计
     */
    private Money totalAmount;

    /**
     * 单席费用
     */
    private Money seatPrice;

    /**
     * 待入账金额
     */
    private Money pendingEntryAmount;
}
