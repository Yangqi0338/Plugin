package com.newzkl.platform.plugin.bi.domain.service;

import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;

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
}
