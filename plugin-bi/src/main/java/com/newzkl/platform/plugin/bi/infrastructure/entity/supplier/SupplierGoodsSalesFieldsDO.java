package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 供应商商品销售宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class SupplierGoodsSalesFieldsDO extends BIBaseDO {
    /** 商品 SPU 主键 */
    protected Long spuId;
    /** 销量 */
    protected Integer salesCount;
    /** 销售额 */
    protected Money salesAmount;
}
