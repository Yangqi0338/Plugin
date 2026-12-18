package com.newzkl.platform.plugin.platform.model.res;

import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 总平台客户商品复审列表项
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformSpuAuditRes extends SpuAuditRes {
    /**
     * 商品所属租户 ID
     */
    private Long tenantId;

    /**
     * 商品最低平台销售价，未定价时为空
     */
    private Money platformSalePrice;
}
