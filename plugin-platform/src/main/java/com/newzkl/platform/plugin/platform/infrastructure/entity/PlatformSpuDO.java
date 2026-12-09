package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import lombok.EqualsAndHashCode;

/**
 * SPU (总平台视角)
 *
 * <p>与 biz {@link com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO} 共用 spu 表,
 * 追加总平台独有价格列 platformSalePrice。</p>
 *
 * <p>价格层级：
 * <ul>
 *   <li>supplyPrice  — 供货价 (供应商定, 如 18 元)</li>
 *   <li>salePrice    — 渠道价 (渠道平台对其下游的卖价, 如 20 元)</li>
 *   <li>platformSalePrice — 平台价 (总平台对最终消费者的卖价, 如 30 元)</li>
 * </ul>
 *
 * @author KC
 */
@TenantTable
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "spu", autoResultMap = true)
public class PlatformSpuDO extends com.newzkl.platform.base.biz.goods.infrastructure.entity.SpuDO {

    /**
     * 租户 ID (所属渠道平台)
     */
    private Long tenantId;

    /**
     * 商品类型 (普通/授权)
     */
    private String commodityType;

    /**
     * 平台销售价 (总平台对消费者的最终定价)
     * @ext 若为空, 对外展示时回退到 salePrice
     */
    private Money platformSalePrice;
}
