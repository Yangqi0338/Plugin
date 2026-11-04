package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商结算宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SettlementFieldsDO extends BIBaseDO {

    /** 本次结算金额增量(冲正为负) */
    protected Money settleAmount;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
