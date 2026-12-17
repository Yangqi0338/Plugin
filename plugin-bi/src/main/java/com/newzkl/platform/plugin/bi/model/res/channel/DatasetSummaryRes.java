package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 数据集概要出参 (数据资源中心卡片)
 *
 * <p>累计条数 + 最新 3 条明细摘要 (原型批注「展示最新3条数据集数据明细合计」)</p>
 */
@Data
public class DatasetSummaryRes implements Serializable {

    /**
     * 数据集类型 (序列化为类型码)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 数据集名称
     */
    private String datasetName;

    /**
     * 累计数据条数 (实时+日表全量聚合)
     */
    private Long total;

    /**
     * 最新明细摘要 (按业务时间倒序, 最多 3 条)
     */
    private List<DatasetRecordRes> latestRecords;
}
