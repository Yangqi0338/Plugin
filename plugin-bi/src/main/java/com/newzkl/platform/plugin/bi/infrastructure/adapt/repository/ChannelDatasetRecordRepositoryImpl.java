package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.ChannelDatasetRecordRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.dataset.ChannelDatasetRecordDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import com.newzkl.platform.plugin.bi.model.dto.ChannelDatasetStatsDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 渠道商数据集明细快照仓储实现
 */
@Repository
@RequiredArgsConstructor
public class ChannelDatasetRecordRepositoryImpl implements ChannelDatasetRecordRepository {

    private final ChannelDatasetRecordDAO datasetRecordDAO;

    @Override
    public ChannelDatasetStatsDTO stats(Long userId, Long storeId) {
        return statsOf(userId, buildStatsWrapper(userId, storeId, null, null));
    }

    @Override
    public ChannelDatasetStatsDTO statsByRange(Long userId, Long storeId, LocalDateTime startTime, LocalDateTime endTime) {
        return statsOf(userId, buildStatsWrapper(userId, storeId, startTime, endTime));
    }

    /**
     * 统计入口 (userId 缺失直接返回全零, 不拼全表口径)
     */
    private ChannelDatasetStatsDTO statsOf(Long userId, QueryWrapper<ChannelDatasetRecordDO> qw) {
        if (userId == null) {
            return new ChannelDatasetStatsDTO();
        }
        return aggregateStats(qw);
    }

    /**
     * 统计查询条件 (userId 数据隔离维度必拼, 区间按记录事件时间收闭区间)
     */
    private QueryWrapper<ChannelDatasetRecordDO> buildStatsWrapper(Long userId, Long storeId,
                                                                   LocalDateTime startTime, LocalDateTime endTime) {
        QueryWrapper<ChannelDatasetRecordDO> qw = new QueryWrapper<ChannelDatasetRecordDO>()
                .select("count(distinct biz_type, biz_no) AS tradeNodes", "count(*) AS trustedEvidence")
                .eq("user_id", userId)
                .ge(startTime != null, "event_time", startTime)
                .le(endTime != null, "event_time", endTime);
        if (storeId != null) {
            qw.eq("store_id", storeId);
        }
        return qw;
    }

    /**
     * 解析聚合结果行 (空结果视为全零, 不返回 null)
     */
    private ChannelDatasetStatsDTO aggregateStats(QueryWrapper<ChannelDatasetRecordDO> qw) {
        ChannelDatasetStatsDTO stats = new ChannelDatasetStatsDTO();
        Map<String, Object> row = datasetRecordDAO.selectMaps(qw).stream().findFirst().orElseGet(Map::of);
        stats.setTradeNodes(row.get("tradeNodes") == null ? 0L : ((Number) row.get("tradeNodes")).longValue());
        stats.setTrustedEvidence(row.get("trustedEvidence") == null ? 0L : ((Number) row.get("trustedEvidence")).longValue());
        return stats;
    }

    @Override
    public List<ChannelDatasetRecordDO> latest(Long userId, DatasetTypeEnum datasetType, Long storeId, int limit) {
        LambdaQueryWrapper<ChannelDatasetRecordDO> wrapper = new LambdaQueryWrapper<>();
        buildFilter(wrapper, userId, datasetType, storeId);
        wrapper.orderByDesc(ChannelDatasetRecordDO::getEventTime);
        wrapper.last("LIMIT " + limit);
        return datasetRecordDAO.selectList(wrapper);
    }

    @Override
    public Page<ChannelDatasetRecordDO> page(Long userId, DatasetTypeEnum datasetType, Long storeId,
                                             long pageNum, long pageSize) {
        LambdaQueryWrapper<ChannelDatasetRecordDO> wrapper = new LambdaQueryWrapper<>();
        buildFilter(wrapper, userId, datasetType, storeId);
        wrapper.orderByDesc(ChannelDatasetRecordDO::getEventTime);
        return datasetRecordDAO.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    /**
     * 拼数据隔离与筛选条件 (userId 数据隔离维度必拼)
     */
    private void buildFilter(LambdaQueryWrapper<ChannelDatasetRecordDO> wrapper,
                             Long userId, DatasetTypeEnum datasetType, Long storeId) {
        wrapper.eq(ChannelDatasetRecordDO::getUserId, userId);
        if (datasetType != null) {
            wrapper.eq(ChannelDatasetRecordDO::getDatasetType, datasetType);
        }
        if (storeId != null) {
            wrapper.eq(ChannelDatasetRecordDO::getStoreId, storeId);
        }
    }
}
