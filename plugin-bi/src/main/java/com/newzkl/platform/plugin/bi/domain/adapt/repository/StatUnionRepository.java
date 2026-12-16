package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 跨表宽表聚合仓储
 *
 * <p>把实时宽表与日宽表合并成**一个集合**后聚合: 用于需要跨表 TOP-N 的指标 ——
 * 单表 LIMIT 无法保证全局 TOP-N, 且两次查询是两个快照(与归档任务重叠时可能重复/漏计)。
 * 非分组指标仍走 {@code StatRealtimeRepository}/{@code StatDayRepository} 的两条查询 + 合并</p>
 */
public interface StatUnionRepository {

    /**
     * 跨表分组聚合
     *
     * @param entityClass 宽表实体
     * @param userId      统计主体, 为 null 不按主体过滤
     * @param from        开始日(含), null 表示该端不限(实时表按事件时间收整天, 日表按业务日期)
     * @param to          结束日(含), null 表示该端不限
     * @param query       字段/分组/排序/限制声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Long userId, LocalDate from, LocalDate to,
                                              QuerySupport query);

    /**
     * 跨表聚合并按业务维度过滤
     *
     * @param entityClass 宽表实体
     * @param dimFilters  维度列过滤(如 user_id/event_type)
     * @param from        开始日(含), null 表示该端不限
     * @param to          结束日(含), null 表示该端不限
     * @param query       字段/分组/排序声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Map<String, Object> dimFilters,
                                              LocalDate from, LocalDate to, QuerySupport query);

    /**
     * 跨表分组聚合(显式时间上下界)
     *
     * @param entityClass 宽表实体
     * @param dimFilters  维度列过滤(单值或集合)
     * @param fromTime    实时表事件时间下界(含)
     * @param toTime      实时表事件时间上界(含)
     * @param fromDate    日表业务日期下界(含)
     * @param toDate      日表业务日期上界(含)
     * @param query       字段/分组/排序/限制声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Map<String, Object> dimFilters,
                                              LocalDateTime fromTime, LocalDateTime toTime,
                                              LocalDate fromDate, LocalDate toDate, QuerySupport query);
}
