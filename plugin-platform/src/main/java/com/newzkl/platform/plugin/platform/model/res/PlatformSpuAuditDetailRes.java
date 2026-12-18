package com.newzkl.platform.plugin.platform.model.res;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 总平台客户商品复审详情
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformSpuAuditDetailRes extends SpuVO {
    /**
     * 商品所属租户 ID
     */
    private Long tenantId;

    /**
     * 商品最低平台销售价，未定价时为空
     */
    private Money platformSalePrice;

    /**
     * 客户商品复审规格
     */
    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class Sku extends SkuVO {
        /**
         * 规格平台销售价，未定价时为空
         */
        private Money platformSalePrice;
    }
}
