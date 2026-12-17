package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 总平台商品
 *
 * <p>供货价由供应商确定，渠道销售价由所属租户确定，平台销售价为授权市场的最低规格采购价</p>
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
     * 平台销售价（授权市场渠道的采购价）
     * @ext 授权市场须复审通过且平台价为正，自有专属渠道保留初审价格
     */
    private Money platformSalePrice;
}
