package com.newzkl.platform.plugin.appmarket.action.cmd;

import com.newzkl.platform.base.common.core.model.money.Money;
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

    /**
     * 调整后项目月营收
     * @ext 运营录入的调整后最终值 (非增量), 未调整不传, 不传按统计营收结算
     */
    private Money adjustedRevenue;
}
