package com.newzkl.platform.plugin.openapi.platform.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 渠道供应商查询条件
 *
 * @author KC
 */
@Data
public class SupplierDetailReq {

    /**
     * 供应商账号 ID
     */
    @NotNull
    @Positive
    private Long supplierId;
}
