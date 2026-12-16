package com.newzkl.platform.plugin.bi.infrastructure.entity.admin;

import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/** 门店商品销售宽表业务字段 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class StoreGoodsSalesFieldsDO extends BIBaseDO {
    /**
     * 门店商品行的成交金额
     */
    protected Money payAmount;
    /** 是否会员订单 */
    protected Boolean memberOrder;
    /** 门店主键 */
    @Index(name = "store_id")
    protected Long storeId;
    /** 渠道商账号 */
    protected Long channelId;
    /** SKU 订单行主键 */
    protected Long skuOrderId;
    /** 商品 SPU 主键 */
    protected Long spuId;
    /** 商品 SKU 主键 */
    protected Long skuId;
    /** 销量 */
    protected Integer salesCount;
}
