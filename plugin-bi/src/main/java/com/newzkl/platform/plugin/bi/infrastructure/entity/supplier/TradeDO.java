package com.newzkl.platform.plugin.bi.infrastructure.entity.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.model.annotation.BITableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 供应商交易宽表(逻辑)
 *
 * <p>粒度 = 一次成交/退款/供货统计事件对某供应商的一份贡献; 查询侧 SUM 还原</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@BITableName(client = AccountEnum.Client.SUPPLIER)
public class TradeDO extends TradeFieldsDO {
}
