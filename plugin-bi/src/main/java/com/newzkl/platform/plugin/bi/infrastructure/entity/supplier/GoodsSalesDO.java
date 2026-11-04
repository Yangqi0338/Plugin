package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商商品销售宽表(逻辑)
 *
 * <p>粒度 = 一次事件中的一条订单/退款明细; 商品订单数由查询侧 COUNT(DISTINCT supplier_order_id) 还原</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class GoodsSalesDO extends GoodsSalesFieldsDO {
}
