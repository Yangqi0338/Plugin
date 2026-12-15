package com.newzkl.platform.plugin.platform.model.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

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
     * 平台销售价（分）
     */
    @NotNull
    @Positive
    private Long platformSalePrice;
}
