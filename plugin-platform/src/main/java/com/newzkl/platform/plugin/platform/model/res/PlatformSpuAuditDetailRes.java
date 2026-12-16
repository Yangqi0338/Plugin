package com.newzkl.platform.plugin.platform.model.res;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 客户商品复审的详情扩展，仅在总平台返回。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformSpuAuditDetailRes extends SpuVO {
    private Long tenantId;

    /** 未定价时为空，不能用渠道价代替。 */
    private Money platformSalePrice;
}
