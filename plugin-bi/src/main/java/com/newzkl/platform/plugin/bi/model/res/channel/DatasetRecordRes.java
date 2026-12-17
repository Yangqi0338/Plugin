package com.newzkl.platform.plugin.bi.model.res.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据集明细记录出参 (行级快照)
 */
@Data
public class DatasetRecordRes implements Serializable {

    /**
     * 记录 id
     */
    private Long id;

    /**
     * 数据集类型 (序列化为类型码)
     */
    private DatasetTypeEnum datasetType;

    /**
     * 存证业务类型码 (BizType code)
     */
    private Integer bizType;

    /**
     * 存证业务编号 (单据号/SPU 编码原文)
     */
    private String bizNo;

    /**
     * 门店 id (渠道商级事件为 null)
     */
    private Long storeId;

    /**
     * 展示快照原文 (block_evidence.subject 同源 JSON, 前端按字段目录解析)
     */
    private String snapshot;

    /**
     * 业务发生时间 (上链成功事件携带的业务时点)
     */
    private LocalDateTime eventTime;
}
