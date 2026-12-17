package com.newzkl.platform.plugin.bi.model.dto.channel;

import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据集动态快照 DTO
 *
 * <p>12h 汇总任务的一行快照: 差值法增量 + 快照时累计, summaryTime 即汇总批次时间</p>
 */
@Data
public class DatasetDynamicDTO implements Serializable {

    /**
     * 渠道商账号 (数据隔离)
     */
    private Long userId;

    /**
     * 门店 id (可空, 空=渠道商级事件)
     */
    private Long storeId;

    /**
     * 数据集类型
     */
    private DatasetTypeEnum datasetType;

    /**
     * 本期新增量 (当前累计-上次快照累计, 无基线时=累计)
     */
    private Long incrementCount;

    /**
     * 快照时累计数据条数
     */
    private Long totalCount;

    /**
     * 汇总批次时间 (同行同批)
     */
    private LocalDateTime summaryTime;
}
