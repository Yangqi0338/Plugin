package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatUnionRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.RealtimeWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.TableNameResolver;
import com.newzkl.platform.plugin.bi.infrastructure.dao.UnionWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 跨表宽表聚合仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StatUnionRepositoryImpl extends RepositorySupport implements StatUnionRepository {

    private final UnionWideTableDAO unionWideTableDAO;

    @Override
    public <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Long userId, LocalDate from, LocalDate to,
                                                     QuerySupport query) {
        Map<String, Object> filters = userId == null ? null : Map.of("user_id", userId);
        return sumUnion(entityClass, filters, from, to, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Map<String, Object> dimFilters,
                                                     LocalDate from, LocalDate to, QuerySupport query) {
        return sumUnion(entityClass, dimFilters,
                from == null ? null : from.atStartOfDay(),
                to == null ? null : to.atTime(LocalTime.MAX),
                from, to, query);
    }

    @Override
    public <T extends BIBaseDO> BizCountMap sumUnion(Class<T> entityClass, Map<String, Object> dimFilters,
                                                     LocalDateTime fromTime, LocalDateTime toTime,
                                                     LocalDate fromDate, LocalDate toDate, QuerySupport query) {
        Map<String, Object> eqFilters = new LinkedHashMap<>();
        Map<String, Collection<?>> inFilters = new LinkedHashMap<>();
        if (dimFilters != null) {
            dimFilters.forEach((column, value) -> {
                if (value == null) {
                    return;
                }
                if (value instanceof Collection<?> values) {
                    inFilters.put(column, values);
                } else {
                    eqFilters.put(column, value);
                }
            });
        }
        BizCountMap countMap = unionWideTableDAO.sumUnionMapOne(
                TableNameResolver.realtimeTable(entityClass),
                TableNameResolver.dayTable(entityClass),
                String.join(", ", UnionWideTableDAO.allColumns(entityClass)),
                eqFilters.isEmpty() ? null : eqFilters,
                inFilters.isEmpty() ? null : inFilters,
                fromTime,
                toTime,
                fromDate,
                toDate,
                query);
        // 空结果 / 整行全 NULL(空表聚合查询) 视为无数据, 返回 null 由调用方判空拦截
        if (countMap == null || countMap.isEmpty() || countMap.stream().allMatch(Objects::isNull)) {
            return null;
        }
        // 金额列以分返回, 映射回实体前按 Money 字段还原, 避免被当作元
        countMap.forEach(row -> RealtimeWideTableDAO.fillMoneyFields(row, entityClass));
        return countMap;
    }
}
