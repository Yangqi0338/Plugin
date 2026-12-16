package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 本月累计宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class MonthSummaryFieldsDO extends BIBaseDO {
    /**
     * 退款所属的原交易主单
     */
    protected Long originalOrderId;
    /** 是否会员订单 */
    protected Boolean memberOrder;
    /** 本月交易额 */
    protected Money gmv;
    /** 本月订单数 */
    protected Integer orderCount;
    /** 本月退款金额 */
    protected Money refundAmount;
    /** 本月新增会员数 */
    protected Integer memberCount;
    /** 本月新入驻数 */
    protected Integer newEnterCount;
}
