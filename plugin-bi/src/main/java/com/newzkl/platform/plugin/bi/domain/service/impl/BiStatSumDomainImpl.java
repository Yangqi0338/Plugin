package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatUnionRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * BI 宽表按时间范围聚合领域服务实现
 *
 * <p>范围语义: 实时宽表只保留当天, 故 {@code MONTH}/{@code TOTAL} = 实时表(今天) + 日表(按范围)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiStatSumDomainImpl implements BiStatSumDomain {

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;
    private final StatUnionRepository unionRepo;

    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Long userId, BiStatRange range,
                                                QuerySupport query) {
        LocalDate today = LocalDate.now();
        if (BiStatRange.TODAY == range) {
            // 今日指标只需实时表, 日表恒没有今天的数据
            return doSum(entityClass, userId, null, today, today, false, query);
        }
        if (BiStatRange.YESTERDAY == range) {
            // 昨日 = 仅日表 biz_date=昨天(实时表只有今天, 昨天区间自动取不到)
            LocalDate yesterday = today.minusDays(1);
            return doSum(entityClass, userId, null, yesterday, yesterday, true, query);
        }
        if (BiStatRange.MONTH == range) {
            return doSum(entityClass, userId, null, today.withDayOfMonth(1), today, true, query);
        }
        return doSum(entityClass, userId, null, null, null, true, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Map<String, Object> dimFilters,
                                                BiStatRange range, QuerySupport query) {
        LocalDate today = LocalDate.now();
        if (BiStatRange.TODAY == range) {
            return doSum(entityClass, null, dimFilters, today, today, false, query);
        }
        if (BiStatRange.YESTERDAY == range) {
            LocalDate yesterday = today.minusDays(1);
            return doSum(entityClass, null, dimFilters, yesterday, yesterday, true, query);
        }
        if (BiStatRange.MONTH == range) {
            return doSum(entityClass, null, dimFilters, today.withDayOfMonth(1), today, true, query);
        }
        return doSum(entityClass, null, dimFilters, null, null, true, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Long userId, DateTime startTime, DateTime endTime,
                                                QuerySupport query) {
        return doSum(entityClass, userId, null, toLocalDate(startTime), toLocalDate(endTime), true, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Map<String, Object> dimFilters,
                                                DateTime startTime, DateTime endTime, QuerySupport query) {
        return doSum(entityClass, null, dimFilters, toLocalDate(startTime), toLocalDate(endTime), true, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumAcrossTables(Class<T> entityClass, Long userId, BiStatRange range,
                                                            QuerySupport query) {
        LocalDate today = LocalDate.now();
        if (BiStatRange.TODAY == range) {
            // 今日指标只需实时表(日表恒没有今天的数据): 无需 UNION
            return doSum(entityClass, userId, null, today, today, false, query);
        }
        if (BiStatRange.YESTERDAY == range) {
            // 昨日仅日表, 不存在跨表合并场景, 走单表明细合并
            LocalDate yesterday = today.minusDays(1);
            return doSum(entityClass, userId, null, yesterday, yesterday, true, query);
        }
        if (BiStatRange.MONTH == range) {
            return unionRepo.sumUnion(entityClass, userId, today.withDayOfMonth(1), today, query);
        }
        return unionRepo.sumUnion(entityClass, userId, null, null, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumAcrossTables(Class<T> entityClass, Long userId, DateTime startTime,
                                                            DateTime endTime, QuerySupport query) {
        return unionRepo.sumUnion(entityClass, userId, toLocalDate(startTime), toLocalDate(endTime), query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumAcrossTables(Class<T> entityClass, Map<String, Object> dimFilters,
                                                            DateTime startTime, DateTime endTime, QuerySupport query) {
        return unionRepo.sumUnion(entityClass, dimFilters, toLocalDate(startTime), toLocalDate(endTime), query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumAcrossTablesByTime(Class<T> entityClass, Map<String, Object> dimFilters,
                                                                  LocalDateTime startTime, LocalDateTime endTime,
                                                                  QuerySupport query) {
        return unionRepo.sumUnion(entityClass, dimFilters,
                startTime,
                endTime,
                startTime == null ? null : startTime.toLocalDate(),
                endTime == null ? null : endTime.toLocalDate(),
                query);
    }

    // ==================== 私有 ====================

    /**
     * 范围聚合主流程: 实时表按事件时间过滤, 日表按业务日期过滤, 两份结果合并
     *
     * @param from       开始日(含), null 表示该端不限
     * @param to         结束日(含), null 表示该端不限
     * @param includeDay 是否叠加日表(仅"今日"类指标不需要)
     * @param dimFilters 业务维度列过滤(逐项等值, 值非空才拼), null 表示不按维度过滤
     */
    private <T extends BIBaseDO> BizCountMap doSum(Class<T> entityClass, Long userId, Map<String, Object> dimFilters,
                                                   LocalDate from, LocalDate to, boolean includeDay,
                                                   QuerySupport query) {
        BizCountMap realtimeMap = realtimeRepo.sum(entityClass, realtimeWrapper(userId, dimFilters, from, to), query);
        if (!includeDay) {
            return realtimeMap;
        }
        BizCountMap dayMap = dayRepo.sum(entityClass, dayWrapper(userId, dimFilters, from, to), query);
        return merge(realtimeMap, dayMap, query);
    }

    /**
     * 主体过滤条件
     */
    private <T extends BIBaseDO> QueryWrapper<T> subjectWrapper(Long userId) {
        QueryWrapper<T> wrapper = new QueryWrapper<>();
        wrapper.eq(userId != null, "user_id", userId);
        return wrapper;
    }

    /**
     * 实时表过滤条件: 主体 + 业务维度 + 事件时间落在 [from 00:00:00, to 23:59:59]
     *
     * <p>实时表内只有当天数据, 但查询区间不含今天(如查某个历史月)时必须靠本条件把当天行排除掉</p>
     */
    private <T extends BIBaseDO> QueryWrapper<T> realtimeWrapper(Long userId, Map<String, Object> dimFilters,
                                                                 LocalDate from, LocalDate to) {
        QueryWrapper<T> wrapper = dimWrapper(userId, dimFilters);
        wrapper.ge(from != null, "event_time", from == null ? null : from.atStartOfDay());
        wrapper.le(to != null, "event_time", to == null ? null : to.atTime(LocalTime.MAX));
        return wrapper;
    }

    /**
     * 日表过滤条件: 主体 + 业务维度 + 业务日期落在 [from, to]
     *
     * <p>日表业务日期 = 记录自身事件时间的日历日(归档任务据此写入), 与实时表的事件时间
     * 过滤口径一致</p>
     */
    private <T extends BIBaseDO> QueryWrapper<T> dayWrapper(Long userId, Map<String, Object> dimFilters,
                                                            LocalDate from, LocalDate to) {
        QueryWrapper<T> wrapper = dimWrapper(userId, dimFilters);
        wrapper.ge(from != null, "biz_date", from);
        wrapper.le(to != null, "biz_date", to);
        return wrapper;
    }

    /**
     * 主体 + 业务维度过滤
     *
     * <p>维度值语义: 单值 = 等值; 集合 = 集合内命中({@code in}); 集合为空落恒假条件, 不退化成全表口径</p>
     */
    private <T extends BIBaseDO> QueryWrapper<T> dimWrapper(Long userId, Map<String, Object> dimFilters) {
        QueryWrapper<T> wrapper = subjectWrapper(userId);
        if (CollUtil.isEmpty(dimFilters)) {
            return wrapper;
        }
        dimFilters.forEach((column, value) -> {
            if (value instanceof Collection<?> values) {
                if (CollUtil.isEmpty(values)) {
                    // 空集合代表"无任何命中", 直接恒假(否则退化成不加条件 = 全表口径)
                    wrapper.apply("1 = 0");
                } else {
                    // 集合 = 集合内命中(批量取一批维度值)
                    wrapper.in(column, values);
                }
                return;
            }
            wrapper.eq(value != null, column, value);
        });
        return wrapper;
    }

    /**
     * hutool DateTime → 业务日期(null 透传, 表示该端不限)
     */
    private LocalDate toLocalDate(DateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return LocalDateTime.ofInstant(dateTime.toInstant(), ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * 合并实时表与日表的聚合结果
     *
     * <p>非分组聚合(单行)逐字段相加; 分组聚合按查询声明的分组列对齐后相加。分组列在 SQL 结果中的
     * 键是 {@code count0} / {@code count1} 等别名, 不能按 Java 类型推断(主键类分组列同样是数值)。
     * 日表独有的分组在实时结果里匹配不到时直接追加。两份来源的排序互不相干, 分组查询的最终顺序
     * 由调用方重排</p>
     */
    private BizCountMap merge(BizCountMap realtimeMap, BizCountMap dayMap, QuerySupport query) {
        if (CollUtil.isEmpty(realtimeMap)) {
            return dayMap;
        }
        if (CollUtil.isEmpty(dayMap)) {
            return realtimeMap;
        }
        List<String> groupKeys = groupKeys(query);
        Set<String> groupValueKeys = groupValueKeys(query);
        if (groupKeys.isEmpty()) {
            // 非分组聚合每张表至多返回一行, 直接逐字段相加
            addInto(realtimeMap.get(0), dayMap.get(0), groupValueKeys);
            return realtimeMap;
        }
        for (Map<String, Object> dayRow : dayMap) {
            Map<String, Object> target = matchGroupRow(realtimeMap, dayRow, groupKeys);
            if (target == null) {
                realtimeMap.add(dayRow);
            } else {
                addInto(target, dayRow, groupValueKeys);
            }
        }
        return realtimeMap;
    }

    /**
     * 分组列在聚合结果中的键: SQL 按分组列顺序生成 {@code count0} / {@code count1} 别名,
     * {@code count(*)} 的别名只用于计数, 不参与分组对齐
     */
    private List<String> groupKeys(QuerySupport query) {
        List<String> keys = new ArrayList<>();
        if (query == null || CollUtil.isEmpty(query.getGroupField())) {
            return keys;
        }
        int aliasIndex = 0;
        for (String field : query.getGroupField()) {
            if (!query.getCountField().equals(field)) {
                keys.add("count" + aliasIndex);
            }
            aliasIndex++;
        }
        return keys;
    }

    /**
     * 分组值在结果中的全部键: {@code countN} 别名与原始分组列名, 合并累加时须跳过
     */
    private Set<String> groupValueKeys(QuerySupport query) {
        Set<String> keys = new HashSet<>();
        if (query == null || CollUtil.isEmpty(query.getGroupField())) {
            return keys;
        }
        int aliasIndex = 0;
        for (String field : query.getGroupField()) {
            keys.add("count" + aliasIndex);
            if (!query.getCountField().equals(field)) {
                keys.add(field);
            }
            aliasIndex++;
        }
        return keys;
    }

    /**
     * 在实时结果里按分组键找同组行
     *
     * @return 同组行; 没有同组返回 null
     */
    private Map<String, Object> matchGroupRow(BizCountMap realtimeMap, Map<String, Object> dayRow,
                                              List<String> groupKeys) {
        for (Map<String, Object> row : realtimeMap) {
            if (sameGroupKey(row, dayRow, groupKeys)) {
                return row;
            }
        }
        return null;
    }

    /**
     * 判断两行是否同一分组: 只比较查询声明的分组列, 聚合结果字段不参与
     */
    private boolean sameGroupKey(Map<String, Object> row, Map<String, Object> dayRow, List<String> groupKeys) {
        for (String key : groupKeys) {
            Object exists = row.get(key);
            Object dayValue = dayRow.get(key);
            if (exists == null ? dayValue != null : !String.valueOf(exists).equals(String.valueOf(dayValue))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 把 source 的数值字段累加进 target(缺失键直接放入); 分组键只用于对齐, 不参与累加
     */
    private void addInto(Map<String, Object> target, Map<String, Object> source, Set<String> groupValueKeys) {
        source.forEach((key, value) -> {
            if (value == null || groupValueKeys.contains(key)) {
                return;
            }
            Object exists = target.get(key);
            if (exists == null) {
                target.put(key, value);
            } else if (exists instanceof Money existsMoney && value instanceof Money valueMoney) {
                target.put(key, existsMoney.add(valueMoney));
            } else if (exists instanceof Number && value instanceof Number) {
                target.put(key, new BigDecimal(exists.toString()).add(new BigDecimal(value.toString())));
            }
        });
    }
}
