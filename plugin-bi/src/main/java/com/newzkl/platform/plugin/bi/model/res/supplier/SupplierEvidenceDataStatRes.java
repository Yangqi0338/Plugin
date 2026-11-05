package com.newzkl.platform.plugin.bi.model.res.supplier;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 供应商存证数据统计
 *
 * <p>对应供应商总页面「存证数据」区块: 类型分布(累计) + 近 30 天趋势</p>
 */
@Data
public class SupplierEvidenceDataStatRes implements Serializable {

    /**
     * 存证类型分布
     */
    private List<SupplierEvidenceTypeItemRes> typeDistribution = new ArrayList<>();

    /**
     * 近 30 天存证趋势
     */
    private List<SupplierEvidenceTrendItemRes> trend = new ArrayList<>();
}
