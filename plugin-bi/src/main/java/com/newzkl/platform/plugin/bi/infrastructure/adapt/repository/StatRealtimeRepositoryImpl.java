package com.newzkl.platform.plugin.bi.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.toolkit.LambdaUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.support.LambdaMeta;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.infrastructure.dao.RealtimeWideTableDAO;
import com.newzkl.platform.plugin.bi.infrastructure.dao.TableNameResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 实时宽表仓储实现
 */
@Repository
@RequiredArgsConstructor
public class StatRealtimeRepositoryImpl extends RepositorySupport implements StatRealtimeRepository {

    private final RealtimeWideTableDAO realtimeDAO;

    @Override
    public int insert(BIBaseDO entity) {
        Map<String, Object> cols = RealtimeWideTableDAO.entityColumns(entity);
        try {
            return realtimeDAO.insert(TableNameResolver.realtimeTable(entity.getClass()), cols.keySet(), cols.values());
        } catch (DuplicateKeyException ignored) {
            // 唯一键冲突 = 同一事件已入库: 返回 0 交由领域层按幂等命中告警; 其他异常原样抛出
            return 0;
        }
    }

    @Override
    public <T extends BIBaseDO, R> Money sumField(Class<T> entityClass, SFunction<T, R> field) {
        return realtimeDAO.sumField(TableNameResolver.realtimeTable(entityClass), columnOf(field));
    }
    
    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass,
                                                   AbstractWrapper<?, ?, ?> queryWrapper,
                                                   QuerySupport querySupport) {
        BizCountMap countMap = realtimeDAO.sumMapOne(TableNameResolver.realtimeTable(entityClass), queryWrapper, querySupport);
        // 空结果 / 整行全 NULL(空表聚合查询) 视为无数据, 返回 null 由调用方判空拦截
        if (countMap == null || countMap.isEmpty() || countMap.stream().allMatch(Objects::isNull)) {
            return null;
        }
        // 金额列以分返回, 映射回实体前按 Money 字段还原, 避免被当作元
        countMap.forEach(row -> RealtimeWideTableDAO.fillMoneyFields(row, entityClass));
        return countMap;
    }

    @Override
    public java.util.List<java.util.Map<String, Object>> selectAll(Class<? extends BIBaseDO> entityClass) {
        return realtimeDAO.selectAll(TableNameResolver.realtimeTable(entityClass));
    }

    @Override
    public int count(Class<? extends BIBaseDO> entityClass) {
        return realtimeDAO.count(TableNameResolver.realtimeTable(entityClass));
    }

    @Override
    public void deleteAll(Class<? extends BIBaseDO> entityClass) {
        realtimeDAO.deleteAll(TableNameResolver.realtimeTable(entityClass));
    }

    @Override
    public List<BIBaseDO> selectByEventTimeBefore(Class<? extends BIBaseDO> entityClass, LocalDateTime cutoff,
                                                  int limit) {
        List<Map<String, Object>> rows = realtimeDAO.selectByEventTimeBefore(
                TableNameResolver.realtimeTable(entityClass), cutoff, limit);
        if (CollUtil.isEmpty(rows)) {
            return new ArrayList<>();
        }
        List<BIBaseDO> list = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            // 金额列以分返回, 映射回实体前按 Money 字段还原, 避免归档时金额口径错位
            RealtimeWideTableDAO.fillMoneyFields(row, entityClass);
            list.add(BeanUtil.toBean(row, entityClass));
        }
        return list;
    }

    @Override
    public void deleteByIds(Class<? extends BIBaseDO> entityClass, List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        realtimeDAO.deleteByIds(TableNameResolver.realtimeTable(entityClass), ids);
    }

    /** SFunction getter 引用 → 蛇形列名(MyBatis-Plus 内置能力) */
    static String columnOf(SFunction<?, ?> field) {
        LambdaMeta meta = LambdaUtils.extract(field);
        String method = meta.getImplMethodName();
        String prop = StrUtil.removePrefix(method, "get");
        prop = StrUtil.lowerFirst(prop);
        return StringUtils.camelToUnderline(prop);
    }
}
