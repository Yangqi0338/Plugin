package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.api.DatasetEvidenceApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.DatasetDynamicRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.domain.support.DatasetEvidenceCardAssembler;
import com.newzkl.platform.plugin.bi.domain.support.DatasetFieldAssembler;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreDatasetDO;
import com.newzkl.platform.plugin.bi.model.dto.StoreBrief;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetDynamicDTO;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetEvidenceDTO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 渠道商数据集统计领域实现
 *
 * <p>宽表行是增量 delta, 必须按当前渠道商账号隔离: userId 缺失返回空结果而非"全体之和";
 * 聚合口径统一走 {@link BiStatSumDomain} (实时+日表合并), 明细分页走快照仓储</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DatasetStatDomainImpl implements DatasetStatDomain {
    /**
     * 趋势默认天数
     */
    private static final int DEFAULT_TREND_DAYS = 30;

    /**
     * 动态卡片取条数 (增量倒序前 3)
     */
    private static final int DYNAMIC_TOP_LIMIT = 3;

    private final BiStatSumDomain statSumDomain;
    private final DatasetDynamicRepository datasetDynamicRepository;
    private final DatasetEvidenceApi datasetEvidenceApi;
    private final StoreContextApi storeContextApi;

    @Override
    public List<DatasetSummaryRes> summary(Long accountId, Long storeId) {
        List<DatasetSummaryRes> list = new ArrayList<>();
        long totalSum = 0L;
        for (DatasetTypeEnum dataset : DatasetTypeEnum.values()) {
            DatasetSummaryRes res = new DatasetSummaryRes();
            res.setDatasetType(dataset);
            res.setDatasetName(dataset.getValue());
            res.setTotal(sumRecordCount(accountId, dataset, storeId, null, null));
            totalSum += res.getTotal();
            list.add(res);
        }
        // 占比按合计归一, 合计为 0 保持全 0
        if (totalSum > 0) {
            BigDecimal base = BigDecimal.valueOf(totalSum);
            for (DatasetSummaryRes res : list) {
                res.setPercent(BigDecimal.valueOf(res.getTotal()).multiply(BigDecimal.valueOf(100)).divide(base, 2, RoundingMode.HALF_UP));
            }
        }
        return list;
    }

    @Override
    public List<DatasetTrendRes> trend(Long accountId, Integer days, Long storeId) {
        int trendDays = days == null || days <= 0 ? DEFAULT_TREND_DAYS : days;
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(trendDays - 1L);

        // 单条聚合按 日期+数据集类型 分组取全量区间, 再按类型拆成逐日序列
        Map<DatasetTypeEnum, Map<String, Long>> countByType = new EnumMap<>(DatasetTypeEnum.class);
        BizCountMap map = statSumDomain.sum(StoreDatasetDO.class, trendDimFilters(accountId, storeId),
                toDateTime(start.atStartOfDay()), toDateTime(today.atTime(23, 59, 59)), trendQuery());
        if (map != null) {
            for (StoreDatasetDO row : map.toList(StoreDatasetDO.class)) {
                if (row.getDatasetType() == null || row.getTrendDate() == null) {
                    continue;
                }
                countByType.computeIfAbsent(row.getDatasetType(), key -> new HashMap<>())
                        .put(row.getTrendDate(),
                                row.getRecordCount() == null ? 0L : row.getRecordCount().longValue());
            }
        }

        // 宽表只落有数据的日期, 按完整日期序列重建结果, 无数据日补 0
        List<DatasetTrendRes> list = new ArrayList<>();
        for (DatasetTypeEnum dataset : DatasetTypeEnum.values()) {
            DatasetTrendRes res = new DatasetTrendRes();
            res.setDatasetType(dataset);
            res.setDatasetName(dataset.getValue());
            Map<String, Long> countByDate = countByType.getOrDefault(dataset, Map.of());
            List<DatasetTrendItemRes> trendList = new ArrayList<>(trendDays);
            for (LocalDate day = start; !day.isAfter(today); day = day.plusDays(1)) {
                DatasetTrendItemRes item = new DatasetTrendItemRes();
                item.setDate(day.toString());
                item.setCount(countByDate.getOrDefault(day.toString(), 0L));
                trendList.add(item);
            }
            res.setTrendList(trendList);
            list.add(res);
        }
        return list;
    }

    @Override
    public DatasetOverviewRes overview(Long accountId, DatasetTypeEnum datasetType, Long storeId) {
        DatasetOverviewRes res = new DatasetOverviewRes();
        LocalDate today = LocalDate.now();
        res.setTotal(sumRecordCount(accountId, datasetType, storeId, null, null));
        res.setMonthNew(sumRecordCount(accountId, datasetType, storeId,
                today.withDayOfMonth(1).atStartOfDay(), today.atTime(23, 59, 59)));
        // 可信存证记录卡片为门店级口径, 未确定门店(渠道商全量视角)出 null 前端隐藏
        if (storeId != null) {
            res.setEvidence(DatasetEvidenceCardAssembler.assemble(datasetType, storeId,
                    storeNameMap(accountId).get(storeId), today));
        }
        return res;
    }

    @Override
    public Page<DatasetRecordRes> page(Long accountId, DatasetTypeEnum datasetType, Long storeId,
                                       long pageNum, long pageSize) {
        // 明细行事实在存证表, 直查存证域分页, subject 明文由装配器服务端解析并脱敏
        Page<DatasetEvidenceDTO> source = datasetEvidenceApi.page(datasetType, storeId, pageNum, pageSize);
        Map<Long, String> storeNames = storeNameMap(accountId);
        Page<DatasetRecordRes> page = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        page.setRecords(source.getRecords().stream()
                .map(evidence -> DatasetFieldAssembler.assemble(datasetType, evidence, storeNames))
                .toList());
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void summarizeDynamic() {
        // 全表按 主体+门店+数据集 分组取当前累计 (实时+日表结果按分组对齐合并)
        BizCountMap map = statSumDomain.sum(StoreDatasetDO.class, (Long) null, BiStatRange.TOTAL, dynamicQuery());
        if (map == null) {
            return;
        }
        LocalDateTime batchTime = LocalDateTime.now();
        Map<Long, Map<Long, List<StoreDatasetDO>>> rowsBySubject = new HashMap<>();
        for (StoreDatasetDO row : map.toList(StoreDatasetDO.class)) {
            if (row.getUserId() == null || row.getDatasetType() == null) {
                continue;
            }
            rowsBySubject.computeIfAbsent(row.getUserId(), key -> new HashMap<>())
                    .computeIfAbsent(row.getStoreId(), key -> new ArrayList<>())
                    .add(row);
        }
        // 逐主体取上次快照基线求差, 差值法不受宽表日归档影响
        for (Map.Entry<Long, Map<Long, List<StoreDatasetDO>>> subjectEntry : rowsBySubject.entrySet()) {
            for (Map.Entry<Long, List<StoreDatasetDO>> storeEntry : subjectEntry.getValue().entrySet()) {
                Long channelId = subjectEntry.getKey();
                Long storeId = storeEntry.getKey();
                LocalDateTime lastBatchTime = datasetDynamicRepository.latestBatchTime(channelId, storeId);
                Map<DatasetTypeEnum, Long> lastTotals = lastBatchTime == null ? Map.of()
                        : datasetDynamicRepository.listByBatchTime(channelId, storeId, lastBatchTime).stream()
                        .collect(Collectors.toMap(DatasetDynamicDTO::getDatasetType,
                                DatasetDynamicDTO::getTotalCount, (first, second) -> first));
                for (StoreDatasetDO row : storeEntry.getValue()) {
                    long cumulative = row.getRecordCount() == null ? 0L : row.getRecordCount();
                    // 无基线(首次汇总/新出现的数据集)增量=累计
                    long increment = lastTotals.containsKey(row.getDatasetType())
                            ? cumulative - lastTotals.get(row.getDatasetType())
                            : cumulative;
                    DatasetDynamicDTO dto = new DatasetDynamicDTO();
                    dto.setChannelId(channelId);
                    dto.setStoreId(storeId);
                    dto.setDatasetType(row.getDatasetType());
                    dto.setIncrementCount(increment);
                    dto.setTotalCount(cumulative);
                    dto.setSummaryTime(batchTime);
                    datasetDynamicRepository.insert(dto);
                }
            }
        }
    }

    @Override
    public List<DatasetDynamicRes> dynamic(Long accountId, Long storeId) {
        LocalDateTime batchTime = datasetDynamicRepository.latestBatchTime(accountId, storeId);
        if (batchTime == null) {
            return List.of();
        }
        return datasetDynamicRepository.listByBatchTime(accountId, storeId, batchTime).stream()
                .filter(row -> row.getIncrementCount() != null && row.getIncrementCount() > 0)
                .sorted(Comparator.comparingLong(DatasetDynamicDTO::getIncrementCount).reversed())
                .limit(DYNAMIC_TOP_LIMIT)
                .map(row -> {
                    DatasetDynamicRes res = new DatasetDynamicRes();
                    res.setDatasetType(row.getDatasetType());
                    res.setDatasetName(row.getDatasetType().getValue());
                    res.setIncrement(row.getIncrementCount());
                    res.setSummaryTime(row.getSummaryTime());
                    return res;
                })
                .toList();
    }

    // ==================== 私有 ====================

    /**
     * 渠道商门店名映射 (来源门店字段脱敏前取真名, 只在本渠道账号门店集内)
     *
     * @param accountId 渠道商账号 id
     * @return storeId → 门店名映射, 无门店返回空映射
     */
    private Map<Long, String> storeNameMap(Long accountId) {
        List<StoreBrief> stores = storeContextApi.listByChannel(accountId);
        if (CollUtil.isEmpty(stores)) {
            return Map.of();
        }
        return stores.stream().collect(Collectors.toMap(StoreBrief::getStoreId,
                StoreBrief::getStoreName, (first, second) -> first));
    }

    /**
     * 聚合累计/区间记录数 (实时+日表合并口径)
     *
     * @param from 开始时间(含, 可空=不限)
     * @param to   结束时间(含, 可空=不限)
     * @return 记录数合计, 无数据返回 0
     */
    private Long sumRecordCount(Long accountId, DatasetTypeEnum datasetType, Long storeId,
                                LocalDateTime from, LocalDateTime to) {
        BizCountMap map = statSumDomain.sum(StoreDatasetDO.class, dimFilters(accountId, datasetType, storeId),
                from == null ? null : toDateTime(from), to == null ? null : toDateTime(to), totalQuery());
        if (map == null) {
            return 0L;
        }
        StoreDatasetDO row = map.toList(StoreDatasetDO.class).stream().findFirst().orElse(null);
        return row == null || row.getRecordCount() == null ? 0L : row.getRecordCount().longValue();
    }

    /**
     * 累计聚合字段声明 (仅 SUM 记录数, 单行结果)
     */
    private ChannelHomeQuery totalQuery() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.addSumField("record_count");
        return query;
    }

    /**
     * 趋势聚合字段声明 (按趋势日期+数据集类型分组 SUM 记录数, 对齐交易走势先例)
     */
    private ChannelHomeQuery trendQuery() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.addField("trend_date");
        query.addField("dataset_type");
        query.addGroupField("trend_date");
        query.addGroupField("dataset_type");
        query.addSumField("record_count");
        return query;
    }

    /**
     * 动态汇总聚合字段声明 (按 主体+门店+数据集 分组 SUM 记录数, 全表口径)
     */
    private ChannelHomeQuery dynamicQuery() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.addField("user_id");
        query.addField("store_id");
        query.addField("dataset_type");
        query.addGroupField("user_id");
        query.addGroupField("store_id");
        query.addGroupField("dataset_type");
        query.addSumField("record_count");
        return query;
    }

    /**
     * 维度过滤 (user_id 数据隔离必拼; storeId 为空时由聚合域自动跳过该条件)
     */
    private Map<String, Object> dimFilters(Long accountId, DatasetTypeEnum datasetType, Long storeId) {
        Map<String, Object> filters = new HashMap<>();
        filters.put("user_id", accountId);
        filters.put("dataset_type", datasetType);
        filters.put("store_id", storeId);
        return filters;
    }

    /**
     * 趋势维度过滤 (跨全部数据集, 仅账号隔离 + 门店; storeId 为空时由聚合域自动跳过该条件)
     */
    private Map<String, Object> trendDimFilters(Long accountId, Long storeId) {
        Map<String, Object> filters = new HashMap<>();
        filters.put("user_id", accountId);
        filters.put("store_id", storeId);
        return filters;
    }

    /**
     * LocalDateTime → hutool DateTime(经 {@code Date} 桥接, 兼容任意 hutool 版本)
     */
    private DateTime toDateTime(LocalDateTime localDateTime) {
        return DateTime.of(Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()));
    }
}
