package com.newzkl.platform.plugin.openapi.platform.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 渠道供应商订单结算配置查询
 *
 * @author KC
 */
@Data
public class SupplierSettlementReq {

    /**
     * 供应商账号 ID 集合
     */
    @NotEmpty
    private List<@NotNull Long> supplierIds;
}
