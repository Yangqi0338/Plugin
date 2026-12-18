package com.newzkl.platform.plugin.bi.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.query.DatasetOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetRecordPageQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetStoreQuery;
import com.newzkl.platform.plugin.bi.model.query.DatasetTrendQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;

import java.util.List;

/**
 * 门店数据资源数据集应用服务
 */
public interface StoreDatasetService {

    /**
     * 数据资源中心概要: 6 大数据集累计条数 + 每数据集最新 3 条明细摘要
     *
     * @param query 筛选 (storeId 可空)
     * @return 6 数据集概要列表
     */
    List<DatasetSummaryRes> summary(DatasetStoreQuery query);

    /**
     * 数据集趋势: 近 N 天各数据集逐日新增
     *
     * @param query 筛选 (days 默认 30, storeId 可空)
     * @return 各数据集逐日趋势
     */
    List<DatasetTrendRes> trend(DatasetTrendQuery query);

    /**
     * 数据集明细页概览: 累计数据记录 + 较上月新增 + 可信存证记录卡片
     *
     * @param query 筛选 (datasetType 必传, storeId 可空)
     * @return 概览指标
     */
    DatasetOverviewRes detailOverview(DatasetOverviewQuery query);

    /**
     * 数据集行级明细分页
     *
     * @param query 筛选 (datasetType 必传, storeId 可空, 分页)
     * @return 分页明细
     */
    Page<DatasetRecordRes> detailPage(DatasetRecordPageQuery query);

    /**
     * 最新数据动态: 最新批次增量最多的前 3 个数据集
     *
     * @param query 筛选 (storeId 可空, 空取渠道商级批次)
     * @return 动态条目列表, 无快照返回空列表
     */
    List<DatasetDynamicRes> dynamic(DatasetStoreQuery query);
}
