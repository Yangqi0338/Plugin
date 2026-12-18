package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 数据集概要出参 (数据资源中心卡片)
 *
 * <p>累计条数 (实时+日表全量聚合)</p>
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
     * 占 6 数据集合计的百分比 (两位小数, 资源结构环形图)
     */
    private BigDecimal percent = BigDecimal.ZERO;
}
