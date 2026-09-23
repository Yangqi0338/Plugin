package com.newzkl.platform.plugin.bi.domain.service;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * BI 宽表按时间范围聚合领域服务
 *
 * <p>统一各 client 查询侧的时间口径: 实时宽表只保留当天数据, 历史行由日归档任务搬到日宽表,
 * 故除"今日"外都必须叠加日表(本月/全部), 由本服务一处实现, 各统计领域服务复用</p>
 */
public interface BiStatSumDomain {

    /**
     * 按时间范围聚合宽表字段
     *
     * <p>字段通过 {@code query} 声明(与既有一致: {@code addSumField}/{@code addField}),
     * 本方法只负责"从哪几张表、按哪个日期范围取数并合并", 不感知具体指标</p>
     *
     * @param entityClass 宽表实体
     * @param userId      统计主体(供应商/渠道商账号), 为 null 表示不按主体过滤
     * @param range       时间范围策略
     * @param query       字段声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Long userId, BiStatRange range,
                                         QuerySupport query);

    /**
     * 按业务维度列过滤后做时间范围聚合
     *
     * <p>供**多端共用的通用事实表**使用(如商品销售宽表: 维度列同时含供应商与渠道商归属, 不按账号主体分表)。
     * 过滤条件逐项拼接: 单值按 {@code 列名 = 值}, 集合按 {@code 列名 in (值...)}(供一次取一批维度值);
     * 与 {@link #sum(Class, Long, BiStatRange, QuerySupport)}
     * 的 {@code userId} 主体过滤互斥使用, 两者都为空即全表口径</p>
     *
     * @param entityClass 宽表实体
     * @param dimFilters  维度列过滤(如 {@code supplier_id} / {@code channel_id}); 值可为单值或集合,
     *                    集合为空表示"无命中"(不退化成全表); 整体为空表示不按维度过滤
     * @param range       时间范围策略
     * @param query       字段声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Map<String, Object> dimFilters, BiStatRange range,
                                         QuerySupport query);

    /**
     * 按显式日期区间聚合宽表字段
     *
     * <p>供"按调用方给的区间取趋势"的指标使用(如供货结算趋势按前端选择的月份区间)。区间是
     * **闭区间整天**(开始日 00:00:00 ~ 结束日 23:59:59): 实时表按 {@code event_time} 过滤
     * (实时表内只有当天, 区间不含今天时自然取不到), 日表按 {@code biz_date}(= 记录自身事件时间的
     * 日历日)过滤。任一端为 null 表示该端不限</p>
     *
     * @param entityClass 宽表实体
     * @param userId      统计主体(供应商/渠道商账号), 为 null 表示不按主体过滤
     * @param startTime   开始时间(含), null 表示不限
     * @param endTime     结束时间(含), null 表示不限
     * @param query       字段声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Long userId, DateTime startTime, DateTime endTime,
                                         QuerySupport query);

    /**
     * 按时间范围聚合宽表字段（**跨表合并成单一集合**后聚合）
     *
     * <p>把实时宽表与日宽表 {@code UNION ALL} 后在外层做一次 {@code GROUP BY / ORDER BY / LIMIT}，
     * 供需要在"合并后的集合"上排序取 TOP-N 的指标使用（如供应商商品销售排行）。与
     * {@link #sum(Class, Long, BiStatRange, QuerySupport)} 的区别：
     * <ul>
     *   <li>能保证**全局 TOP-N**：单表分别 {@code LIMIT} 时，同一分组可能在两表各排第 N+1，合并后却是第 1；</li>
     *   <li>只有**一个快照**：两条单表 SQL 是两个快照，与 00:00 归档任务重叠时可能把同一行算两次或漏掉；</li>
     *   <li>{@link BiStatRange#TODAY} 仍走单表（日表恒没有今天的数据），不做 UNION。</li>
     * </ul>
     * 行顺序 = SQL 的 {@code order by} 结果，调用方无需再排（非 union 路径的合并结果顺序不可靠，仍需重排）</p>
     *
     * @param entityClass 宽表实体
     * @param userId      统计主体(供应商/渠道商账号), 为 null 表示不按主体过滤
     * @param range       时间范围策略
     * @param query       字段/分组/排序/限制声明(排行类指标用 {@code initSortField} + {@code setLimit})
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumAcrossTables(Class<T> entityClass, Long userId, BiStatRange range,
                                                     QuerySupport query);

    /**
     * 按显式日期区间做跨表聚合（语义同 {@link #sumAcrossTables(Class, Long, BiStatRange, QuerySupport)}）
     *
     * @param entityClass 宽表实体
     * @param userId      统计主体, 为 null 表示不按主体过滤
     * @param startTime   开始时间(含, 整天), null 表示不限
     * @param endTime     结束时间(含, 整天), null 表示不限
     * @param query       字段/分组/排序/限制声明
     * @return 聚合结果, 无数据返回 null
     */
    <T extends BIBaseDO> BizCountMap sumAcrossTables(Class<T> entityClass, Long userId, DateTime startTime,
                                                     DateTime endTime, QuerySupport query);
}
