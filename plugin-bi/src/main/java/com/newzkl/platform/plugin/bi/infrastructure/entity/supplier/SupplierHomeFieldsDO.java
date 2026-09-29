package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/** 供应商首页宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SupplierHomeFieldsDO extends BIBaseDO {
    /** 在架供货 SKU */
    protected Integer onShelfSkuCount;
    /** 待审核数 */
    protected Integer pendingAuditCount;
    /** 已分发市场数 */
    protected Integer distributedMarketCount;
    /** 覆盖渠道数 */
    protected Integer coveredChannelCount;
    /** 本月供货订单数 */
    protected Integer monthSupplyOrderCount;
    /** 本月结算金额 */
    protected Money monthSettleAmount;
    /** 回款及时率 */
    protected BigDecimal settlementRate;
}
