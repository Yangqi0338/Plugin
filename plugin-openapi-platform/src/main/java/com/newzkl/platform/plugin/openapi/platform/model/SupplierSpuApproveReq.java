package com.newzkl.platform.plugin.openapi.platform.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 供应商 SPU 审核通过同步入参
 *
 * @author KC
 */
@Data
public class SupplierSpuApproveReq implements Serializable {

    /**
     * SKU 销售价调整
     */
    private Map<Long, String> skuSalePriceMap;
}
