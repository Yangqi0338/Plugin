package com.newzkl.platform.plugin.platform.model.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 平台 SPU 审核通过入参
 *
 * @author KC
 */
@Data
public class PlatformSpuAuditPassReq {

    /**
     * SPU ID
     */
    @NotNull
    private Long spuId;

    /**
     * 全规格统一平台价，与逐规格平台价二选一
     */
    private Money platformSalePrice;

    /**
     * 各规格的平台销售价，按 SKU ID 覆盖全部有效规格
     */
    private Map<Long, @NotNull Money> skuPlatformSalePriceJson;
}
