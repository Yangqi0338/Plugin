package com.newzkl.platform.plugin.mmt.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * MMT 余额与 CCI币账户用户列表行数据
 */
@Data
public class MmtPurseUserDTO {

    /**
     * 会员ID
     */
    private Long accountId;

    /**
     * 会员昵称
     */
    private String nickname;

    /**
     * 会员头像
     */
    private String head;

    /**
     * 累计结算金额
     */
    private Money settledAmount;

    /**
     * 可提现金额
     */
    private Money balanceAmount;
}
