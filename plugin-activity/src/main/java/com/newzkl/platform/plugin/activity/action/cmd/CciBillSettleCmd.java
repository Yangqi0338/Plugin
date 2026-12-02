package com.newzkl.platform.plugin.activity.action.cmd;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * CCI 月账单结算入参命令集
 *
 * @author noah
 */
public class CciBillSettleCmd {

    /**
     * 确认结算入参
     *
     * @author noah
     */
    @Data
    public static class Settle extends BaseReq {

        /**
         * 结算单ID
         * @ext 账单行主键, 结算按单进行
         */
        @NotNull
        private Long billId;

        /**
         * 调整项目月营收
         * @ext 运营录入的调整后最终值 (非增量), 实际结算分红 = 本值 × 账单快照分红比例
         */
        @NotNull
        private Money adjustedRevenue;

        /**
         * 操作人账号ID
         * @ext 登录态注入, 留痕用
         */
        @OauthUserId(required = false)
        private Long operatorAccountId;
    }
}
