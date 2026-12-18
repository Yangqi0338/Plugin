package com.newzkl.platform.plugin.bi.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetDynamicRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetTrendRes;

import java.util.List;

/**
 * 门店数据资源数据集统计领域服务
 *
 * <p>概览/趋势/动态汇总走数据集宽表聚合, 行级明细走明细快照表; 全部按渠道商账号隔离
 * (userId 缺失返回空, 拒绝跨主体聚合), storeId 传值时按单店过滤</p>
 */
public interface DatasetStatDomain {

    /**
     * 数据资源中心概要: 6 大数据集累计条数
     *
     * @param accountId 渠道商账号 (必填)
     * @param storeId   门店 id (可空, 空按渠道商全部门店)
     * @return 6 数据集概要列表 (固定 6 项, 顺序按类型码)
     */
    List<DatasetSummaryRes> summary(Long accountId, Long storeId);

    /**
     * 数据集趋势: 近 N 天各数据集逐日新增
     *
     * @param accountId 渠道商账号 (必填)
     * @param days      天数 (默认 30)
     * @param storeId   门店 id (可空)
     * @return 各数据集逐日趋势 (完整日期序列, 无数据日补 0)
     */
    List<DatasetTrendRes> trend(Long accountId, Integer days, Long storeId);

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

    /**
     * 12h 动态汇总: 各主体各数据集当前累计与上次快照求差, 写入新批次
     *
     * <p>差值法基线取自上次快照 totalCount, 不受宽表日归档影响; 无基线(首次/新数据集)增量=累计;
     * 事务内整批写入, 重复调度产生新批次而非重复行</p>
     */
    void summarizeDynamic();

    /**
     * 最新数据动态: 最新批次中增量最多的前 3 个数据集
     *
     * @param accountId 渠道商账号 (必填)
     * @param storeId   门店 id (可空, 空取渠道商级批次)
     * @return 增量>0 的前 3 项, 无快照返回空列表
     */
    List<DatasetDynamicRes> dynamic(Long accountId, Long storeId);
}
