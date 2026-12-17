package com.newzkl.platform.plugin.bi.model.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道数据集统计 DTO (bi_dataset_record 聚合结果)
 *
 * @author noah
 */
@Data
public class ChannelDatasetStatsDTO implements Serializable {

    /**
     * 交易节点数 (已成功上链业务事件数, 按 bizType+bizNo 去重, 同事件归集多数据集分片只计一)
     */
    private Long tradeNodes;

    /**
     * 可信存证数 (6 类数据集数量合计, 行数口径, 每行 recordCount=1)
     */
    private Long trustedEvidence;
}
