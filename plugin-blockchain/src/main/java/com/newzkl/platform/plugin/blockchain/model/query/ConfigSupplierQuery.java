package com.newzkl.platform.plugin.blockchain.model.query;

import lombok.Data;



import lombok.EqualsAndHashCode;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 供应商区块链配置查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ConfigSupplierQuery extends QuerySupport {

    /**
     * 供应商id
     */
    private Long supplierId;
}
