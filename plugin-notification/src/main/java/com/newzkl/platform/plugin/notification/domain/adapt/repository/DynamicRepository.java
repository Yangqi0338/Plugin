package com.newzkl.platform.plugin.notification.domain.adapt.repository;

import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;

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
     * 按类型与日期查隐藏原始行
     *
     * @param type      动态类型
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 统计类隐藏原始行集合
     */
    List<DynamicDO> listRawByTypeAndDate(DynamicEnum.Type type, String eventDate);

    /**
     * 查某类型当日汇总行
     *
     * @param type      动态类型
     * @param eventDate 事件日期 yyyy-MM-dd
     * @return 汇总行, 未命中返回 null
     */
    DynamicDO findSummary(DynamicEnum.Type type, String eventDate);

    /**
     * 更新汇总行统计数值
     *
     * @param id          汇总行 id
     * @param metricValue 统计数值
     */
    void updateSummaryMetric(Long id, Long metricValue);
}
