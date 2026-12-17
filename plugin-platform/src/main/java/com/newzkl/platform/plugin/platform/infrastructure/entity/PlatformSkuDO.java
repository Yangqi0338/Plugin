package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.SkuDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 授权市场商品规格
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sku", autoResultMap = true)
public class PlatformSkuDO extends SkuDO {
    /**
     * 规格平台销售价
     */
    private Money platformSalePrice;
}
