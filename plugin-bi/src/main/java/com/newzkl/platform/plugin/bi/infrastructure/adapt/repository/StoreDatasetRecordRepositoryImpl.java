package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StoreDatasetRecordRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.dataset.StoreDatasetRecordDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.StoreDatasetRecordDO;
import com.newzkl.platform.plugin.bi.model.dto.StoreDatasetStatsDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Map;

/**
 * 渠道商数据集明细快照仓储实现 (明细行读已改走存证表, 只留聚合统计)
 */
@Repository
@RequiredArgsConstructor
public class StoreDatasetRecordRepositoryImpl implements StoreDatasetRecordRepository {

    private final StoreDatasetRecordDAO datasetRecordDAO;

    @Override
    public StoreDatasetStatsDTO stats(Long userId, Long storeId) {
        return statsOf(userId, buildStatsWrapper(userId, storeId));
    }

    /**
     * 统计入口 (userId 缺失直接返回全零, 不拼全表口径)
     */
    private StoreDatasetStatsDTO statsOf(Long userId, QueryWrapper<StoreDatasetRecordDO> qw) {
        if (userId == null) {
            return new StoreDatasetStatsDTO();
        }
        return aggregateStats(qw);
    }

    /**
     * 统计查询条件 (userId 数据隔离维度必拼, 累计总量不限时间区间)
     */
    private QueryWrapper<StoreDatasetRecordDO> buildStatsWrapper(Long userId, Long storeId) {
        QueryWrapper<StoreDatasetRecordDO> qw = new QueryWrapper<StoreDatasetRecordDO>()
                .select("count(distinct biz_type, biz_no) AS tradeNodes", "count(*) AS trustedEvidence")
                .eq("user_id", userId);
        if (storeId != null) {
            qw.eq("store_id", storeId);
        }
        return qw;
    }

    /**
     * 解析聚合结果行 (空结果视为全零, 不返回 null)
     */
    private StoreDatasetStatsDTO aggregateStats(QueryWrapper<StoreDatasetRecordDO> qw) {
        StoreDatasetStatsDTO stats = new StoreDatasetStatsDTO();
        Map<String, Object> row = datasetRecordDAO.selectMaps(qw).stream().findFirst().orElseGet(Map::of);
        stats.setTradeNodes(row.get("tradeNodes") == null ? 0L : ((Number) row.get("tradeNodes")).longValue());
        stats.setTrustedEvidence(row.get("trustedEvidence") == null ? 0L : ((Number) row.get("trustedEvidence")).longValue());
        return stats;
    }
}
