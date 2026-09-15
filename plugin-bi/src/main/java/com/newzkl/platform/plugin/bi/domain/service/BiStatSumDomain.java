package com.newzkl.platform.plugin.bi.domain.service;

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
}
