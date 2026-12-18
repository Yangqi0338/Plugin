package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetDynamicDTO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据集动态快照仓储端口
 */
public interface DatasetDynamicRepository {

    /**
     * 写入一条动态快照
     *
     * @param row 快照行 (summaryTime 即批次时间, 同批各行一致)
     */
    void insert(DatasetDynamicDTO row);

    /**
     * 查主体最新汇总批次时间
     *
     * @param channelId 渠道 id (数据隔离, 必填)
     * @param storeId   门店 id (可空, 空取渠道商级批次)
     * @return 最新批次时间, 无快照返回 null
     */
    LocalDateTime latestBatchTime(Long channelId, Long storeId);

    /**
     * 按批次时间取整批快照行
     *
     * @param channelId 渠道 id (数据隔离, 必填)
     * @param storeId   门店 id (可空, 空取渠道商级批次)
     * @param batchTime 批次时间 (来自 {@link #latestBatchTime})
     * @return 该批全部快照行, 永不为 null
     */
    List<DatasetDynamicDTO> listByBatchTime(Long channelId, Long storeId, LocalDateTime batchTime);
}
