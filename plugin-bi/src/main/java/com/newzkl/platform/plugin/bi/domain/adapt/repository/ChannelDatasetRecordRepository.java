package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import com.newzkl.platform.plugin.bi.model.dto.ChannelDatasetStatsDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;

import java.util.List;

/**
 * 渠道商数据集明细快照仓储端口
 */
public interface ChannelDatasetRecordRepository {

    /**
     * 数据集聚合统计 (单次聚合 IO)
     *
     * <p>交易节点按 bizType+bizNo 去重 (同事件归集多数据集分片只计一, 上链失败/重试不落库不计数),
     * 可信存证为行数合计 (6 类数据集数量合计口径)</p>
     *
     * @param userId  渠道商账号 (数据隔离, 必填)
     * @param storeId 门店 id (可空, 空为登录渠道商全部门店汇总)
     * @return 统计结果, userId 空返回全零
     */
    ChannelDatasetStatsDTO stats(Long userId, Long storeId);

    /**
     * 查最新明细快照 (按业务时间倒序)
     *
     * @param userId      渠道商账号 (数据隔离, 必填)
     * @param datasetType 数据集类型 (可空, 空取全部数据集)
     * @param storeId     门店 id (可空, 空不按门店过滤)
     * @param limit       取条数
     * @return 快照行, 永不为 null
     */
    List<ChannelDatasetRecordDO> latest(Long userId, DatasetTypeEnum datasetType, Long storeId, int limit);

    /**
     * 分页查明细快照 (按业务时间倒序)
     *
     * @param userId      渠道商账号 (数据隔离, 必填)
     * @param datasetType 数据集类型 (必填)
     * @param storeId     门店 id (可空, 空不按门店过滤)
     * @param pageNum     页码(从 1 开始)
     * @param pageSize    页大小
     * @return 分页结果
     */
    Page<ChannelDatasetRecordDO> page(Long userId, DatasetTypeEnum datasetType, Long storeId, long pageNum, long pageSize);
}
