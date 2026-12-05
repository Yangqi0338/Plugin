package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分红账单结算命令
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendSettleCommand extends BaseReq {

    /**
     * 账单ID
     */
    @NotNull
    private Long billId;
}
