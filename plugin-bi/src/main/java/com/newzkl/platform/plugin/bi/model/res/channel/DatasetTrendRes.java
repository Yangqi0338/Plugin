package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 数据集趋势出参 (近 N 天 × 各数据集逐日新增)
 */
@Data
public class DatasetTrendRes implements Serializable {

    /**
     * 数据集类型 (序列化为类型码)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 数据集名称
     */
    private String datasetName;

    /**
     * 逐日趋势 (完整日期序列, 无数据日补 0)
     */
    private List<DatasetTrendItemRes> trendList;
}
