package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

/** 首页概况宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class OverviewFieldsDO extends BIBaseDO {
    /** 交易额 */
    protected Money gmv;
    /** 支付金额 */
    protected Money payAmount;
    /** 支付订单数 */
    protected Integer payOrderCount;
    /** 订单数 */
    protected Integer orderCount;
    /** 新增会员数 */
    protected Integer memberCount;
    /** 上链存证数 */
    protected Integer evidenceCount;
    /** 新增商品数 */
    protected Integer newGoodsCount;
    /** 新增门店数 */
    protected Integer newStoreCount;
}
