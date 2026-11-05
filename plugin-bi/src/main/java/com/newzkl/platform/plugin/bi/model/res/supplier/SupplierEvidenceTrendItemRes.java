package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商存证趋势数据点
 */
@Data
public class SupplierEvidenceTrendItemRes implements Serializable {

    /**
     * 日期
     *
     * @ext 格式 MM-dd
     */
    private String date;

    /**
     * 当日存证数
     *
     * @ext 单位条
     */
    private Long count;
}
