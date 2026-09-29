package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 市场商品销售宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class MarketGoodsSalesFieldsDO extends BIBaseDO {
    /** 市场主键 */
    protected Long marketId;
    /** 商品 SPU 主键 */
    protected Long spuId;
    /** 商品 SKU 主键 */
    protected Long skuId;
    /** SKU 订单行主键 */
    protected Long skuOrderId;
    /** 销量 */
    protected Integer salesCount;
    /** 销售额 */
    protected Money salesAmount;
}
