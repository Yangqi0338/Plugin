package com.newzkl.platform.plugin.bi.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendItemRes;

import java.util.List;

/**
 * 渠道商数据资源数据集统计领域服务
 *
 * <p>概览/趋势走数据集宽表聚合, 行级明细走明细快照表; 全部按渠道商账号隔离
 * (userId 缺失返回空, 拒绝跨主体聚合), storeId 传值时按单店过滤</p>
 */
public interface DatasetStatDomain {

    /**
     * 数据资源中心概要: 6 大数据集累计条数 + 每数据集最新 3 条明细摘要
     *
     * @param accountId 渠道商账号 (必填)
     * @param storeId   门店 id (可空, 空按渠道商全部门店)
     * @return 6 数据集概要列表 (固定 6 项, 顺序按类型码)
     */
    List<DatasetSummaryRes> summary(Long accountId, Long storeId);

    /**
     * 数据集趋势: 近 N 天逐日新增
     *
     * @param accountId   渠道商账号 (必填)
     * @param datasetType 数据集类型 (必填)
     * @param days        天数 (默认 30)
     * @param storeId     门店 id (可空)
     * @return 逐日趋势 (完整日期序列, 无数据日补 0)
     */
    List<DatasetTrendItemRes> trend(Long accountId, DatasetTypeEnum datasetType, Integer days, Long storeId);

    /**
     * 数据集明细页概览: 累计数据记录 + 较上月新增
     *
     * @param accountId   渠道商账号 (必填)
     * @param datasetType 数据集类型 (必填)
     * @param storeId     门店 id (可空)
     * @return 概览指标
     */
    DatasetOverviewRes overview(Long accountId, DatasetTypeEnum datasetType, Long storeId);

    /**
     * 数据集行级明细分页 (按业务时间倒序)
     *
     * @param accountId   渠道商账号 (必填)
     * @param datasetType 数据集类型 (必填)
     * @param storeId     门店 id (可空)
     * @param pageNum     页码(从 1 开始)
     * @param pageSize    页大小
     * @return 分页明细 (快照原文随行)
     */
    Page<DatasetRecordRes> page(Long accountId, DatasetTypeEnum datasetType, Long storeId, long pageNum, long pageSize);
}
