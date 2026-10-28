package com.newzkl.platform.plugin.bi.model.res.admin;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 存证链存证数据统计
 *
 * <p>对应原型「存证数据」区块: 类型分布(累计) + 近 30 天趋势。</p>
 */
@Data
public class EvidenceDataStatRes implements Serializable {

    /** 存证类型分布 */
    private List<EvidenceTypeItemRes> typeDistribution = new ArrayList<>();

    /** 近 30 天存证趋势 */
    private List<EvidenceTrendItemRes> trend = new ArrayList<>();
}
