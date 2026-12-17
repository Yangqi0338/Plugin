package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.ChannelDatasetRecordRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.DatasetStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelDatasetDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.dataset.ChannelDatasetRecordDO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
     * 概要接口每数据集最新明细条数 (原型批注「展示最新3条数据集数据明细合计」)
     */
    private static final int SUMMARY_LATEST_LIMIT = 3;

    /**
     * 趋势默认天数
     */
    private static final int DEFAULT_TREND_DAYS = 30;

    private final BiStatSumDomain statSumDomain;
    private final ChannelDatasetRecordRepository datasetRecordRepository;

    @Override
    public List<DatasetSummaryRes> summary(Long accountId, Long storeId) {
        List<DatasetSummaryRes> list = new ArrayList<>();
        for (DatasetTypeEnum dataset : DatasetTypeEnum.values()) {
            DatasetSummaryRes res = new DatasetSummaryRes();
            res.setDatasetType(dataset);
            res.setDatasetName(dataset.getValue());
            res.setTotal(sumRecordCount(accountId, dataset, storeId, null, null));
            res.setLatestRecords(toRecordRes(datasetRecordRepository
                    .latest(accountId, dataset, storeId, SUMMARY_LATEST_LIMIT)));
            list.add(res);
        }
        return list;
    }

    @Override
    public List<DatasetTrendItemRes> trend(Long accountId, DatasetTypeEnum datasetType, Integer days, Long storeId) {
        int trendDays = days == null || days <= 0 ? DEFAULT_TREND_DAYS : days;
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(trendDays - 1L);

        // 宽表只落有数据的日期, 按完整日期序列重建结果, 无数据日补 0
        Map<String, ChannelDatasetDO> rowsByDate = new HashMap<>();
        BizCountMap map = statSumDomain.sum(ChannelDatasetDO.class, dimFilters(accountId, datasetType, storeId),
                toDateTime(start.atStartOfDay()), toDateTime(today.atTime(23, 59, 59)), trendQuery());
        if (map != null) {
            for (ChannelDatasetDO row : map.toList(ChannelDatasetDO.class)) {
                if (row.getTrendDate() != null) {
                    rowsByDate.put(row.getTrendDate(), row);
                }
            }
        }

        List<DatasetTrendItemRes> list = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(today); day = day.plusDays(1)) {
            DatasetTrendItemRes item = new DatasetTrendItemRes();
            item.setDate(day.toString());
            ChannelDatasetDO row = rowsByDate.get(day.toString());
            item.setCount(row == null || row.getRecordCount() == null ? 0L : row.getRecordCount().longValue());
            list.add(item);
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
        return res;
    }

    @Override
    public Page<DatasetRecordRes> page(Long accountId, DatasetTypeEnum datasetType, Long storeId,
                                       long pageNum, long pageSize) {
        Page<ChannelDatasetRecordDO> page = datasetRecordRepository
                .page(accountId, datasetType, storeId, pageNum, pageSize);
        return TransferUtils.transferPage(page, DatasetRecordRes.class);
    }

    // ==================== 私有 ====================

    /**
     * 聚合累计/区间记录数 (实时+日表合并口径)
     *
     * @param from 开始时间(含, 可空=不限)
     * @param to   结束时间(含, 可空=不限)
     * @return 记录数合计, 无数据返回 0
     */
    private Long sumRecordCount(Long accountId, DatasetTypeEnum datasetType, Long storeId,
                                LocalDateTime from, LocalDateTime to) {
        BizCountMap map = statSumDomain.sum(ChannelDatasetDO.class, dimFilters(accountId, datasetType, storeId),
                from == null ? null : toDateTime(from), to == null ? null : toDateTime(to), totalQuery());
        if (map == null) {
            return 0L;
        }
        ChannelDatasetDO row = map.toList(ChannelDatasetDO.class).stream().findFirst().orElse(null);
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
     * 趋势聚合字段声明 (按趋势日期分组 SUM 记录数, 对齐交易走势先例)
     */
    private ChannelHomeQuery trendQuery() {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.addField("trend_date");
        query.addGroupField("trend_date");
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
     * 快照行转出参
     */
    private List<DatasetRecordRes> toRecordRes(List<ChannelDatasetRecordDO> rows) {
        return TransferUtils.transfers(rows, DatasetRecordRes.class);
    }

    /** LocalDateTime → hutool DateTime(经 {@code Date} 桥接, 兼容任意 hutool 版本) */
    private DateTime toDateTime(LocalDateTime localDateTime) {
        return DateTime.of(Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()));
    }
}
