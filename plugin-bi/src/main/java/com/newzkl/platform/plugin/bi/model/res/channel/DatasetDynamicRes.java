package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据集动态出参 (最新数据动态卡片)
 *
 * <p>最新批次中增量最多的前 3 个数据集</p>
 */
@Data
public class DatasetDynamicRes implements Serializable {

    /**
     * 数据集类型 (序列化为类型码)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 数据集名称
     */
    private String datasetName;

    /**
     * 本期新增数据条数
     */
    private Long increment;

    /**
     * 汇总批次时间 (前端据此展示动态时间)
     */
    private LocalDateTime summaryTime;
}
