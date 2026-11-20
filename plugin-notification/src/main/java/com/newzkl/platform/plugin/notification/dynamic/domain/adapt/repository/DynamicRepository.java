package com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicDO;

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
     * @return true 插入成功, false 唯一键冲突已存在
     */
    boolean insertIgnoreDuplicate(DynamicDO dynamicDO);

    /**
     * 查最新可见动态
     *
     * @param limit 条数
     * @return 可见动态集合, 按业务事件时间倒序
     */
    List<DynamicDO> listLatest(int limit);

    /**
     * 按类型与日期查隐藏原始行
     *
     * @param typeCode  动态类型编码
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 统计类隐藏原始行集合
     */
    List<DynamicDO> listRawByTypeAndDate(Integer typeCode, String eventDate);

    /**
     * 查某类型当日汇总行
     *
     * @param typeCode  动态类型编码
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 汇总行, 未命中返回 null
     */
    DynamicDO findSummary(Integer typeCode, String eventDate);

    /**
     * 更新汇总行统计数值
     *
     * @param id          汇总行 id
     * @param metricValue 统计数值
     */
    void updateSummaryMetric(Long id, Long metricValue);
}
