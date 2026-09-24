package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商供货结算趋势宽表(按月)
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class SupplierSettleTrendDO extends BIBaseDO {

    /** 月份(yyyy-MM。跨年同月分属不同行, 不要用中文"3月") */
    private String month;

    /** 结算金额
     * @ext 落库 BIGINT(分)
     */
    private Money amount;
}
