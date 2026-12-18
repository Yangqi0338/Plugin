package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.DatasetDynamicRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.dataset.DatasetDynamicDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.DatasetDynamicDO;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetDynamicDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据集动态快照仓储实现
 */
@Repository
@RequiredArgsConstructor
public class DatasetDynamicRepositoryImpl implements DatasetDynamicRepository {

    private final DatasetDynamicDAO datasetDynamicDAO;

    @Override
    public void insert(DatasetDynamicDTO row) {
        DatasetDynamicDO entity = new DatasetDynamicDO();
        entity.setChannelId(row.getChannelId());
        entity.setStoreId(row.getStoreId());
        entity.setDatasetType(row.getDatasetType());
        entity.setIncrementCount(row.getIncrementCount());
        entity.setTotalCount(row.getTotalCount());
        entity.setSummaryTime(row.getSummaryTime());
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        datasetDynamicDAO.insert(entity);
    }

    @Override
    public LocalDateTime latestBatchTime(Long channelId, Long storeId) {
        LambdaQueryWrapper<DatasetDynamicDO> wrapper = baseWrapper(channelId, storeId)
                .orderByDesc(DatasetDynamicDO::getSummaryTime)
                .last("LIMIT 1");
        DatasetDynamicDO row = datasetDynamicDAO.selectOne(wrapper);
        return row == null ? null : row.getSummaryTime();
    }

    @Override
    public List<DatasetDynamicDTO> listByBatchTime(Long channelId, Long storeId, LocalDateTime batchTime) {
        List<DatasetDynamicDO> rows = datasetDynamicDAO.selectList(baseWrapper(channelId, storeId)
                .eq(DatasetDynamicDO::getSummaryTime, batchTime));
        return rows.stream().map(this::toDto).toList();
    }

    /**
     * 拼主体过滤条件 (channelId 数据隔离必拼; storeId 空=渠道商级事件按 IS NULL 匹配)
     */
    private LambdaQueryWrapper<DatasetDynamicDO> baseWrapper(Long channelId, Long storeId) {
        LambdaQueryWrapper<DatasetDynamicDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DatasetDynamicDO::getChannelId, channelId);
        if (storeId == null) {
            wrapper.isNull(DatasetDynamicDO::getStoreId);
        } else {
            wrapper.eq(DatasetDynamicDO::getStoreId, storeId);
        }
        return wrapper;
    }

    /**
     * 快照行转 DTO
     */
    private DatasetDynamicDTO toDto(DatasetDynamicDO row) {
        DatasetDynamicDTO dto = new DatasetDynamicDTO();
        dto.setChannelId(row.getChannelId());
        dto.setStoreId(row.getStoreId());
        dto.setDatasetType(row.getDatasetType());
        dto.setIncrementCount(row.getIncrementCount());
        dto.setTotalCount(row.getTotalCount());
        dto.setSummaryTime(row.getSummaryTime());
        return dto;
    }
}
