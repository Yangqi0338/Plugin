package com.newzkl.platform.plugin.activity.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分佣已入账金额按受益账号分组汇总行
 *
 * <p>平台钱包用户列表「累计结算金额」口径: 一行一个受益账号的已入账 (ENTERED)
 * 分佣合计, 无已入账记录的账号不在结果中, 调用方按缺省 0 处理</p>
 *
 * @author noah
 */
@Data
public class CciCommissionEnteredSumDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 受益账号ID
     * @ext 分佣记录 benefit_account_id
     */
    private Long accountId;

    /**
     * 已入账分佣合计
     * @ext 余额科目为 balance_amount 合计, CCI 科目为 cci_amount 合计
     */
    private Money amount;
}
