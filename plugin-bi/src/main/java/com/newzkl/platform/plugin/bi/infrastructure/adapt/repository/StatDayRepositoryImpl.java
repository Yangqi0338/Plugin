package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.DayWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.RealtimeWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.TableNameResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 日宽表仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StatDayRepositoryImpl extends RepositorySupport implements StatDayRepository {

    private final DayWideTableDAO dayDAO;

    @Override
    public int insert(BIBaseDO entity, LocalDate bizDate) {
        Map<String, Object> cols = RealtimeWideTableDAO.entityColumns(entity);
        try {
            return dayDAO.insert(TableNameResolver.dayTable(entity.getClass()), cols.keySet(), cols.values(), bizDate);
        } catch (DuplicateKeyException ignored) {
            // 唯一键冲突 = 同一事件已入库: 返回 0 交由调用方按幂等命中处理; 其他异常原样抛出
            return 0;
        }
    }

    @Override
    public <T extends BIBaseDO, R> Money sumField(Class<T> entityClass, DateTime from, DateTime to,
                                                  SFunction<T, R> field) {
        return dayDAO.sumField(TableNameResolver.dayTable(entityClass), from, to,
                StatRealtimeRepositoryImpl.columnOf(field));
    }

    @Override
    public int count(Class<? extends BIBaseDO> entityClass, DateTime from, DateTime to) {
        return dayDAO.count(TableNameResolver.dayTable(entityClass), from, to);
    }

    @Override
    public List<Map<String, Object>> selectByDateRange(Class<? extends BIBaseDO> entityClass, DateTime from, DateTime to) {
        return dayDAO.selectByDateRange(TableNameResolver.dayTable(entityClass), from, to);
    }

    @Override
    public void deleteAll(Class<? extends BIBaseDO> entityClass) {
        dayDAO.deleteAll(TableNameResolver.dayTable(entityClass));
    }
    
    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, AbstractWrapper<?, ?, ?> queryWrapper, QuerySupport querySupport) {
        BizCountMap countMap = dayDAO.sumMapOne(TableNameResolver.dayTable(entityClass), queryWrapper, querySupport);
        // 空结果 / 整行全 NULL(空表聚合查询) 视为无数据, 返回 null 由调用方判空拦截
        if (countMap == null || countMap.isEmpty() || countMap.stream().allMatch(Objects::isNull)) {
            return null;
        }
        // 金额列以分返回, 映射回实体前按 Money 字段还原, 避免被当作元
        countMap.forEach(row -> RealtimeWideTableDAO.fillMoneyFields(row, entityClass));
        return countMap;
    }
}
