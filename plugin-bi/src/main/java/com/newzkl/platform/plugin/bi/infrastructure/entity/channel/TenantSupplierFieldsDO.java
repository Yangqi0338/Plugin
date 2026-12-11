package com.newzkl.platform.plugin.bi.infrastructure.entity.channel;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户供应商统计宽表业务字段
 *
 * <p>一行 = 一次支付成功事件中某供应商在租户渠道下的成交汇总；
 * user_id 存渠道账号 ID，supplier_id 存供应商账号 ID。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class TenantSupplierFieldsDO extends BIBaseDO {

    /**
     * 供应商账号 ID
     */
    protected Long supplierId;

    /**
     * 售出商品件数
     */
    protected Long goodsCount;

    /**
     * 成交金额
     */
    protected Money tradeAmount;
}
