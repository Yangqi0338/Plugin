package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供应商存证类型分布项
 */
@Data
public class SupplierEvidenceTypeItemRes implements Serializable {

    /** 存证类型码 */
    private Integer type;

    /** 存证类型名称(枚举未配置时为空) */
    private String typeName;

    /** 存证数(条) */
    private Long count;

    /** 占比(%), 保留 2 位小数 */
    private BigDecimal ratio;
}
