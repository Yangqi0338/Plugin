package com.newzkl.platform.plugin.openapi.platform.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import lombok.Data;

/**
 * 渠道供应商详情
 *
 * @author KC
 */
@Data
public class SupplierDetailRes {

    /**
     * 供应商账号 ID
     */
    private Long id;

    /**
     * 供应商名称
     */
    private String name;

    /**
     * 供应商状态
     */
    private SupplierEnum.State state;
}
