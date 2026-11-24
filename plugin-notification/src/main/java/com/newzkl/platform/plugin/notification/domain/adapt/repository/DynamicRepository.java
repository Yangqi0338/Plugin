package com.newzkl.platform.plugin.notification.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;

import java.util.Collection;
import java.util.List;

/**
 * 智能可信动态仓储
 *
 * @author noah
 */
public interface DynamicRepository {

    /**
     * 插入动态, 唯一键冲突视为重复静默跳过
     *
     * @param dynamicDO 动态行
     */
    void insertIgnoreDuplicate(DynamicDO dynamicDO);

    /**
     * 查最新可见动态, 库层按类型过滤
     *
     * @param limit     条数
     * @param typeCodes 启用的类型编码集合
     * @return 可见动态集合, 按业务事件时间倒序
     */
    List<DynamicDO> listLatest(int limit, Collection<Integer> typeCodes);

    /**
     * 按类型与日期统计可见原始行数
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 行数
     */
    long countVisibleRaw(Collection<Integer> typeCodes, String eventDate);

    /**
     * 按类型与日期去重业务单号统计可见原始行数
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 去重业务单号数
     */
    long countDistinctBizNo(Collection<Integer> typeCodes, String eventDate);

    /**
     * 按类型与日期取可见原始行统计数值最大值
     *
     * @param typeCodes 类型编码集合
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return metric_value 最大值, 无非空值返回 null
     */
    Long maxMetricValue(Collection<Integer> typeCodes, String eventDate);

    /**
     * 任务计次聚合: 一般任务按去重业务单号计 1 次, 视频批次事件按批次条数计
     *
     * @param typeCodes     类型编码集合
     * @param videoTypeCode 视频批次类型编码
     * @param eventDate     事件日期 yyyy-MM-dd
     * @return 任务次数
     */
    long sumTaskCount(Collection<Integer> typeCodes, Integer videoTypeCode, String eventDate);

    /**
     * 汇总行插入或按唯一键更新, 重复执行覆盖统计数值
     *
     * @param summaryRow 汇总行
     */
    void upsertSummary(DynamicDO summaryRow);
}
