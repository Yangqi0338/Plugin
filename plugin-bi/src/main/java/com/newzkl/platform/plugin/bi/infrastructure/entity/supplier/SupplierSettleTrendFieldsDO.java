package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商结算趋势宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SupplierSettleTrendFieldsDO extends BIBaseDO {
    /** 月份 */
    protected String month;
    /** 结算金额 */
    protected Money amount;
}
