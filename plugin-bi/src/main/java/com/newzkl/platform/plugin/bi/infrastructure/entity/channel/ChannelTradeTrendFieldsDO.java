package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 渠道交易趋势宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ChannelTradeTrendFieldsDO extends BIBaseDO {
    /** 趋势日 */
    protected String trendDate;
    /** 销售额 */
    protected Money salesAmount;
    /** 订单数 */
    protected Integer orderCount;
}
