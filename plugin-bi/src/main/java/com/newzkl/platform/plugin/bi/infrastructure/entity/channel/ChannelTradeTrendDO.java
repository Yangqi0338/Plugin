package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 渠道商交易走势宽表
 *
 * <p>支付成功事件记账(销售额/订单数), 按业务日期逐日一条; 查询侧按 trend_date 分组得本周/本月趋势</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.CHANNEL)
public class ChannelTradeTrendDO extends BIBaseDO {

    /** 趋势日(业务事件日期 yyyy-MM-dd)
     * @ext 支付成功时取 occurredAt 日期; 查询按此分组得逐日销售额/订单数
     */
    private String trendDate;

    /** 销售额(元)
     * @ext 支付成功时 +amount
     */
    private BigDecimal salesAmount;

    /** 订单数
     * @ext 支付成功时 +1
     */
    private Integer orderCount;
}