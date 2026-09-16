package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

import java.time.LocalDate;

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
     * @param entityClass 宽表实体(决定两张表名与共有列清单)
     * @param userId      统计主体, 为 null 不按主体过滤
     * @param from        开始日(含), null 表示该端不限(实时表按 event_time 收整天, 日表按 biz_date)
     * @param to          结束日(含), null 表示该端不限
     * @param query       字段/分组/排序/限制声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Long userId, LocalDate from, LocalDate to,
                                              QuerySupport query);
}
