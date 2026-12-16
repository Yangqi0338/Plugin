package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 商品销售宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class GoodsSalesFieldsDO extends BIBaseDO {
    /** SKU 订单行主键 */
    protected Long skuOrderId;
    /** 商品 SPU 主键 */
    protected Long spuId;
    /** 商品 SKU 主键 */
    protected Long skuId;
    /** 供应商账号 */
    protected Long supplierId;
    /** 渠道商账号 */
    protected Long channelId;
    /** 销量 */
    protected Integer salesCount;
    /** 供货金额 */
    protected Money supplyAmount;
    /** C 端付款金额 */
    protected Money payAmount;
    /** 是否会员订单 */
    protected Boolean memberOrder;
}
