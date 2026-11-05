package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierBlockchainStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierEvidenceTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierEvidenceTypeItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 供应商端存证链统计领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierBlockchainStatDomainImpl implements SupplierBlockchainStatDomain {

    /** 趋势固定天数(含今日) */
    private static final int TREND_DAYS = 30;

    private static final DateTimeFormatter TREND_DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    private final BiStatSumDomain statSumDomain;

    private final StatDayRepository dayRepo;

    @Override
    public SupplierEvidenceOverviewRes overview(Long supplierId) {
        if (supplierId == null) {
            log.warn("[BI][supplier][blockchain] 总览查询缺少供应商账号, fail-closed 返回空结果");
            return emptyOverview();
        }

        QuerySupport todayQuery = new QuerySupport();
        todayQuery.addSumField("evidence_count");
        BizCountMap todayMap = statSumDomain.sum(SupplierEvidenceOverviewDO.class, supplierId,
                BiStatRange.TODAY, todayQuery);

        QuerySupport yesterdayQuery = new QuerySupport();
        yesterdayQuery.addSumField("evidence_count");
        BizCountMap yesterdayMap = statSumDomain.sum(SupplierEvidenceOverviewDO.class, supplierId,
                BiStatRange.YESTERDAY, yesterdayQuery);

        QuerySupport totalQuery = new QuerySupport();
        totalQuery.addSumField("evidence_count", "cert_issue_count", "verify_count");
        BizCountMap totalMap = statSumDomain.sum(SupplierEvidenceOverviewDO.class, supplierId,
                BiStatRange.TOTAL, totalQuery);

        SupplierEvidenceOverviewRes res = new SupplierEvidenceOverviewRes();
        res.setTodayEvidenceCount(count(todayMap, "evidence_count"));
        res.setYesterdayEvidenceCount(count(yesterdayMap, "evidence_count"));
        res.setTotalEvidenceCount(count(totalMap, "evidence_count"));
        res.setTotalCertCount(count(totalMap, "cert_issue_count"));
        res.setTotalVerifyCount(count(totalMap, "verify_count"));
        return res;
    }

    @Override
    public SupplierEvidenceDataStatRes evidenceStatistics(Long supplierId) {
        if (supplierId == null) {
            log.warn("[BI][supplier][blockchain] 存证数据查询缺少供应商账号, fail-closed 返回空结果");
            return emptyEvidenceStatistics();
        }

        SupplierEvidenceDataStatRes res = new SupplierEvidenceDataStatRes();
        res.setTypeDistribution(typeDistribution(supplierId));
        res.setTrend(trend(supplierId));
        return res;
    }

    /**
     * 存证类型分布(当前供应商累计口径)
     *
     * <p>按类型分组求和, 占比 = 类型计数 / 当前供应商全部计数; 数量降序、类型码升序保证稳定。</p>
     */
    private List<SupplierEvidenceTypeItemRes> typeDistribution(Long supplierId) {
        QuerySupport query = new QuerySupport();
        query.addField("biz_type");
        query.addGroupField("biz_type");
        query.addSumField("evidence_count");
        BizCountMap countMap = statSumDomain.sum(SupplierEvidenceTypeDO.class, supplierId,
                BiStatRange.TOTAL, query);

        List<TypeCount> rows = new ArrayList<>();
        if (CollUtil.isNotEmpty(countMap)) {
            for (Map<String, Object> row : countMap) {
                Integer type = intValue(row.get("biz_type"));
                if (type == null) {
                    continue;
                }
                rows.add(new TypeCount(type, longValue(row.get("evidence_count"))));
            }
        }
        long total = rows.stream().mapToLong(TypeCount::count).sum();
        rows.sort(Comparator.comparingLong(TypeCount::count).reversed()
                .thenComparingInt(TypeCount::type));

        List<SupplierEvidenceTypeItemRes> list = new ArrayList<>(rows.size());
        for (TypeCount row : rows) {
            SupplierEvidenceTypeItemRes item = new SupplierEvidenceTypeItemRes();
            item.setType(row.type());
            BizType typeEnum = BizType.of(row.type());
            item.setTypeName(typeEnum == null ? null : typeEnum.getDesc());
            item.setCount(row.count());
            item.setRatio(ratio(row.count(), total));
            list.add(item);
        }
        return list;
    }

    /**
     * 近 30 天存证趋势(含今日, 当前供应商)
     *
     * <p>过去 29 天日表查询显式追加 user_id 并按业务日期分组; 今日走范围聚合的 TODAY
     * (内部按 event_time 过滤并追加 user_id); 缺失日期补 0。</p>
     */
    private List<SupplierEvidenceTrendItemRes> trend(Long supplierId) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);

        Map<LocalDate, Long> countByDate = new HashMap<>();
        QuerySupport dayQuery = new QuerySupport();
        dayQuery.addField("biz_date");
        dayQuery.addGroupField("biz_date");
        dayQuery.addSumField("evidence_count");
        BizCountMap dayMap = dayRepo.sum(SupplierEvidenceTypeDO.class, new QueryWrapper<SupplierEvidenceTypeDO>()
                .eq("user_id", supplierId)
                .between("biz_date", start, today.minusDays(1)), dayQuery);
        if (CollUtil.isNotEmpty(dayMap)) {
            for (Map<String, Object> row : dayMap) {
                LocalDate date = toLocalDate(row.get("biz_date"));
                if (date != null) {
                    countByDate.put(date, longValue(row.get("evidence_count")));
                }
            }
        }

        QuerySupport todayQuery = new QuerySupport();
        todayQuery.addSumField("evidence_count");
        BizCountMap todayMap = statSumDomain.sum(SupplierEvidenceTypeDO.class, supplierId,
                BiStatRange.TODAY, todayQuery);
        return buildTrend(start, today, countByDate, count(todayMap, "evidence_count"));
    }

    private List<SupplierEvidenceTrendItemRes> buildTrend(LocalDate start, LocalDate today,
                                                          Map<LocalDate, Long> countByDate, long todayCount) {
        List<SupplierEvidenceTrendItemRes> list = new ArrayList<>(TREND_DAYS);
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate date = start.plusDays(i);
            SupplierEvidenceTrendItemRes item = new SupplierEvidenceTrendItemRes();
            item.setDate(date.format(TREND_DATE_FORMAT));
            item.setCount(date.equals(today) ? todayCount : countByDate.getOrDefault(date, 0L));
            list.add(item);
        }
        return list;
    }

    private SupplierEvidenceOverviewRes emptyOverview() {
        SupplierEvidenceOverviewRes res = new SupplierEvidenceOverviewRes();
        res.setTotalEvidenceCount(0L);
        res.setTodayEvidenceCount(0L);
        res.setYesterdayEvidenceCount(0L);
        res.setTotalCertCount(0L);
        res.setTotalVerifyCount(0L);
        return res;
    }

    private SupplierEvidenceDataStatRes emptyEvidenceStatistics() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);
        SupplierEvidenceDataStatRes res = new SupplierEvidenceDataStatRes();
        res.setTrend(buildTrend(start, today, Map.of(), 0L));
        return res;
    }

    /**
     * 读取聚合值
     *
     * <p>实时表与日表合并后 SUM 结果可能是 BigDecimal, 统一按原始数值转 long, 不走 Integer 截断</p>
     */
    private long count(BizCountMap countMap, String field) {
        if (CollUtil.isEmpty(countMap)) {
            return 0L;
        }
        return longValue(CollUtil.getFirst(countMap).get(field));
    }

    private long longValue(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString()).longValue();
        }
        return 0L;
    }

    private Integer intValue(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString()).intValue();
        }
        return null;
    }

    private BigDecimal ratio(long count, long total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(count)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (value instanceof CharSequence text) {
            return LocalDate.parse(text.toString());
        }
        return null;
    }

    /** 分组行: 类型码 + 累计存证数 */
    private record TypeCount(Integer type, long count) {
    }
}
