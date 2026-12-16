package com.newzkl.platform.plugin.platform.model.res;

import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 客户商品复审的列表扩展，仅在总平台返回。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformSpuAuditRes extends SpuAuditRes {
    private Long tenantId;

    /** 未定价时为空，不能用渠道价代替。 */
    private Money platformSalePrice;
}
