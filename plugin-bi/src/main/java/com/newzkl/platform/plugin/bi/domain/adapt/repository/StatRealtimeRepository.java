package com.newzkl.platform.plugin.bi.domain.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实时宽表仓储
 *
 * <p>表维度: 所有实时宽表(dws_realtime_*) 的通用操作。
 * 字段通过 {@link SFunction} 引用实体 getter, 不传字符串列名。</p>
 */
public interface StatRealtimeRepository {

    /**
     * 插入一条记录(动态列)
     *
     * <p>同一事件重复投递由 event_id 唯一键挡下, 实现层按幂等命中返回 0; 其他写入错误照常抛出</p>
     *
     * @return 影响行数; 0 表示同一事件已写入(event_id 唯一键命中), 属幂等命中
     */
    int insert(BIBaseDO entity);

    /** SUM(指定字段), 通用所有数值字段 */
    <T extends BIBaseDO, R> Money sumField(Class<T> entityClass, SFunction<T, R> field);
    
    <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass,
                                            AbstractWrapper<?, ?, ?> queryWrapper,
                                            QuerySupport querySupport);
    
    /**
     * 查询全部行(供归档)
     *
     * @deprecated 归档已改为 {@link #selectByEventTimeBefore(Class, LocalDateTime, int)} 按 eventTime 分批筛选
     */
    @Deprecated
    java.util.List<java.util.Map<String, Object>> selectAll(Class<? extends BIBaseDO> entityClass);

    /** COUNT(*) */
    int count(Class<? extends BIBaseDO> entityClass);

    /**
     * 清空表
     *
     * @deprecated 归档已改为 {@link #deleteByIds(Class, List)} 按主键精确删除, 避免误删并发写入
     */
    @Deprecated
    void deleteAll(Class<? extends BIBaseDO> entityClass);

    /**
     * 按 eventTime 分批查询待归档记录(event_time &lt; cutoff)
     *
     * @param entityClass 实时宽表实体
     * @param cutoff      归档截止时间(当天 00:00:00), 严格小于
     * @param limit       单批条数
     * @return 待归档记录; 无数据返回空集合, 永不为 null
     */
    List<BIBaseDO> selectByEventTimeBefore(Class<? extends BIBaseDO> entityClass, LocalDateTime cutoff, int limit);

    /**
     * 按主键精确删除(归档成功后清理本批次)
     *
     * @param entityClass 实时宽表实体
     * @param ids         本批次已成功写入日表的主键
     */
    void deleteByIds(Class<? extends BIBaseDO> entityClass, List<Long> ids);
}
