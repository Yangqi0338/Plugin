package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 交易趋势宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class TradeFieldsDO extends BIBaseDO {
    /** 交易额 */
    protected Money amount;
    /** 上链量 */
    protected Integer onChainCount;
}
