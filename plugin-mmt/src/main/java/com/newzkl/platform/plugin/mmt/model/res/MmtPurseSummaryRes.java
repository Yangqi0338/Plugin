package com.newzkl.platform.plugin.mmt.model.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

/**
 * MMT 钱包科目汇总出参
 */
@Data
public class MmtPurseSummaryRes {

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
     * 已使用金额 (仅采购金科目)
     */
    private Money usedAmount;

    /**
     * 剩余席位数 (仅商品席位科目)
     */
    private Long remainingSeats;

    /**
     * 已使用席位数 (仅商品席位科目)
     */
    private Long usedSeats;

    /**
     * 商品席位总数 (仅商品席位科目)
     */
    private Long totalSeats;

    /**
     * 单席费用 (仅商品席位科目)
     */
    private Money seatPrice;

    /**
     * 待入账金额 (仅余额与 CCI币账户)
     */
    private Money pendingEntryAmount;
}
