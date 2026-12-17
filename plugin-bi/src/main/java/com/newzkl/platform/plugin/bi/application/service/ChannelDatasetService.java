package com.newzkl.platform.plugin.bi.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.query.ChannelDatasetQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendItemRes;

import java.util.List;

/**
 * 渠道商数据资源数据集应用服务
 */
public interface ChannelDatasetService {

    /**
     * 数据资源中心概要: 6 大数据集累计条数 + 每数据集最新 3 条明细摘要
     *
     * @param query 筛选 (storeId 可空)
     * @return 6 数据集概要列表
     */
    List<DatasetSummaryRes> summary(ChannelDatasetQuery query);

    /**
     * 数据集趋势: 近 N 天逐日新增
     *
     * @param query 筛选 (datasetType 必传, days 默认 30, storeId 可空)
     * @return 逐日趋势
     */
    List<DatasetTrendItemRes> trend(ChannelDatasetQuery query);

    /**
     * 数据集明细页概览: 累计数据记录 + 较上月新增
     *
     * @param query 筛选 (datasetType 必传, storeId 可空)
     * @return 概览指标
     */
    DatasetOverviewRes detailOverview(ChannelDatasetQuery query);

    /**
     * 数据集行级明细分页
     *
     * @param query 筛选 (datasetType 必传, storeId 可空, 分页)
     * @return 分页明细
     */
    Page<DatasetRecordRes> detailPage(ChannelDatasetQuery query);
}
