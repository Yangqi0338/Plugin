package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 渠道首页宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ChannelHomeFieldsDO extends BIBaseDO {
    /** 订单金额 */
    protected Money orderAmount;
    /** 订单数 */
    protected Integer orderCount;
    /** 收益 */
    protected Money income;
    /** 是否会员订单 */
    protected Boolean memberOrder;
}
