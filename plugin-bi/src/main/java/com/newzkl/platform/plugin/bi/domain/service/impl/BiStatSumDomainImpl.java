package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * BI 宽表按时间范围聚合领域服务实现
 *
 * <p>范围语义: 实时宽表只保留当天(历史行由 {@code DwsDayArchiveTask} 搬走), 故
 * {@code MONTH}/{@code TOTAL} = 实时表(今天) + 日表(按范围), 两份结果逐字段相加。
 * 过滤条件用非 lambda 的 {@link QueryWrapper} 组装: 基类 {@link BIBaseDO} 是抽象实体,
 * MyBatis-Plus 的 lambda 列解析需要实体 TableInfo, 抽象基类不满足</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiStatSumDomainImpl implements BiStatSumDomain {

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;

    @Override
    public <T extends BIBaseDO> BizCountMap sum(Class<T> entityClass, Long userId, BiStatRange range,
                                                QuerySupport query) {
        BizCountMap realtimeMap = realtimeRepo.sum(entityClass, subjectWrapper(userId), query);
        if (BiStatRange.TODAY == range) {
            return realtimeMap;
        }
        BizCountMap dayMap = dayRepo.sum(entityClass, dayWrapper(userId, range), query);
        return merge(realtimeMap, dayMap);
    }

    // ==================== 私有 ====================

    /**
     * 主体过滤条件(实时表: 历史行已归档, 表内即当天)
     */
    private <T extends BIBaseDO> QueryWrapper<T> subjectWrapper(Long userId) {
        QueryWrapper<T> wrapper = new QueryWrapper<>();
        wrapper.eq(userId != null, "user_id", userId);
        return wrapper;
    }

    /**
     * 日表过滤条件: 主体 + 业务日期范围
     */
    private <T extends BIBaseDO> QueryWrapper<T> dayWrapper(Long userId, BiStatRange range) {
        QueryWrapper<T> wrapper = subjectWrapper(userId);
        if (BiStatRange.MONTH == range) {
            LocalDate today = LocalDate.now();
            wrapper.between("biz_date", today.withDayOfMonth(1), today);
        }
        return wrapper;
    }

    /**
     * 合并实时表与日表的聚合结果
     *
     * <p>只支持非分组聚合(结果恒为单行): 分组类查询的合并需要按分组键对齐, 不在本服务范围,
     * 遇到多行时告警并退化为"仅实时表"</p>
     */
    private BizCountMap merge(BizCountMap realtimeMap, BizCountMap dayMap) {
        if (CollUtil.isEmpty(realtimeMap)) {
            return dayMap;
        }
        if (CollUtil.isEmpty(dayMap)) {
            return realtimeMap;
        }
        if (realtimeMap.size() > 1 || dayMap.size() > 1) {
            log.warn("[BI] 范围聚合只支持非分组查询, 已退化为仅实时表: realtimeRows={}, dayRows={}",
                    realtimeMap.size(), dayMap.size());
            return realtimeMap;
        }
        Map<String, Object> target = realtimeMap.get(0);
        dayMap.get(0).forEach((key, value) -> {
            if (value == null) {
                return;
            }
            Object exists = target.get(key);
            if (exists == null) {
                target.put(key, value);
            } else if (exists instanceof Number && value instanceof Number) {
                target.put(key, new BigDecimal(exists.toString()).add(new BigDecimal(value.toString())));
            }
        });
        return realtimeMap;
    }
}
