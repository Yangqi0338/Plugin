package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 供应商商品销售宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class GoodsSalesFieldsDO extends BIBaseDO {

    /** 供应商订单标识(当前模型取平台订单主键) */
    protected Long supplierOrderId;

    /** 订单商品明细主键 */
    protected Long orderItemId;

    /** 退款明细主键 */
    protected Long refundItemId;

    /** 商品 SPU 主键 */
    protected Long spuId;

    /** 商品 SKU 主键 */
    protected Long skuId;

    /** 成交时品牌快照 */
    protected Long brandId;

    /** 本次成交数量 */
    protected BigDecimal saleQty;

    /** 本次商品成交金额 */
    protected Money saleAmount;

    /** 本次成功退货数量 */
    protected BigDecimal refundQty;

    /** 本次商品退款金额 */
    protected Money refundAmount;

    /** 业务日 yyyy-MM-dd */
    protected String statDate;
}
