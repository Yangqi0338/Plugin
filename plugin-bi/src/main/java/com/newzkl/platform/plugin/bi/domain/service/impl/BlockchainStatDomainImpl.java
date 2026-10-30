package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.BlockchainOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceTypeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.EvidenceVerifyDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.enums.EvidenceTypeEnum;
import com.newzkl.platform.base.common.core.model.enums.EvidenceVerifyChannel;
import com.newzkl.platform.base.common.core.model.enums.EvidenceVerifyResult;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTypeItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyChannelItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import lombok.RequiredArgsConstructor;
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
 * 存证链统计领域服务实现(平台端)
 */
@Service
@RequiredArgsConstructor
public class BlockchainStatDomainImpl implements BlockchainStatDomain {

    /** 趋势固定天数(含今日) */
    private static final int TREND_DAYS = 30;

    private static final DateTimeFormatter TREND_DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd");

    private final BiStatSumDomain statSumDomain;

    private final StatDayRepository dayRepo;

    @Override
    public BlockchainOverviewRes overview() {
        QuerySupport todayQuery = new QuerySupport();
        todayQuery.addSumField("evidence_count");
        BizCountMap todayMap = statSumDomain.sum(BlockchainOverviewDO.class, (Long) null,
                BiStatRange.TODAY, todayQuery);

        QuerySupport yesterdayQuery = new QuerySupport();
        yesterdayQuery.addSumField("evidence_count");
        BizCountMap yesterdayMap = statSumDomain.sum(BlockchainOverviewDO.class, (Long) null,
                BiStatRange.YESTERDAY, yesterdayQuery);

        QuerySupport totalQuery = new QuerySupport();
        totalQuery.addSumField("evidence_count", "cert_issue_count", "verify_count");
        BizCountMap totalMap = statSumDomain.sum(BlockchainOverviewDO.class, (Long) null,
                BiStatRange.TOTAL, totalQuery);

        BlockchainOverviewRes res = new BlockchainOverviewRes();
        res.setTodayEvidenceCount(count(todayMap, "evidence_count"));
        res.setYesterdayEvidenceCount(count(yesterdayMap, "evidence_count"));
        res.setTotalEvidenceCount(count(totalMap, "evidence_count"));
        res.setTotalCertCount(count(totalMap, "cert_issue_count"));
        res.setTotalVerifyCount(count(totalMap, "verify_count"));
        return res;
    }

    @Override
    public EvidenceDataStatRes evidenceStatistics() {
        EvidenceDataStatRes res = new EvidenceDataStatRes();
        res.setTypeDistribution(typeDistribution());
        res.setTrend(trend());
        return res;
    }

    /**
     * 存证类型分布(累计口径)
     *
     * <p>按类型分组求和, 类型与存证数为累计值; 占比 = 类型计数 / 全部计数。
     * 排序按数量降序、类型码升序, 保证同数量时输出稳定。</p>
     */
    private List<EvidenceTypeItemRes> typeDistribution() {
        QuerySupport query = new QuerySupport();
        query.addField("biz_type");
        query.addGroupField("biz_type");
        query.addSumField("evidence_count");
        BizCountMap countMap = statSumDomain.sum(EvidenceTypeDO.class, (Long) null, BiStatRange.TOTAL, query);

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

        List<EvidenceTypeItemRes> list = new ArrayList<>(rows.size());
        for (TypeCount row : rows) {
            EvidenceTypeItemRes item = new EvidenceTypeItemRes();
            item.setType(row.type());
            EvidenceTypeEnum typeEnum = EvidenceTypeEnum.of(row.type());
            item.setTypeName(typeEnum == null ? null : typeEnum.getDesc());
            item.setCount(row.count());
            item.setRatio(ratio(row.count(), total));
            list.add(item);
        }
        return list;
    }

    /**
     * 近 30 天存证趋势(含今日)
     *
     * <p>日表没有今日数据、实时表只有今日且没有 biz_date, 无法用同一分组查询覆盖两表:
     * 过去 29 天走日表按业务日期分组(一次查询), 今日走实时表求和(一次查询), 缺失日期补 0。</p>
     */
    private List<EvidenceTrendItemRes> trend() {
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);

        Map<LocalDate, Long> countByDate = new HashMap<>();
        QuerySupport dayQuery = new QuerySupport();
        dayQuery.addField("biz_date");
        dayQuery.addGroupField("biz_date");
        dayQuery.addSumField("evidence_count");
        BizCountMap dayMap = dayRepo.sum(EvidenceTypeDO.class, new QueryWrapper<EvidenceTypeDO>()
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
        BizCountMap todayMap = statSumDomain.sum(EvidenceTypeDO.class, (Long) null,
                BiStatRange.TODAY, todayQuery);
        long todayCount = count(todayMap, "evidence_count");

        List<EvidenceTrendItemRes> list = new ArrayList<>(TREND_DAYS);
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate date = start.plusDays(i);
            EvidenceTrendItemRes item = new EvidenceTrendItemRes();
            item.setDate(date.format(TREND_DATE_FORMAT));
            item.setCount(date.equals(today) ? todayCount : countByDate.getOrDefault(date, 0L));
            list.add(item);
        }
        return list;
    }

    @Override
    public VerifyQueryStatRes verifyStatistics() {
        QuerySupport todayQuery = new QuerySupport();
        todayQuery.addField("verify_result");
        todayQuery.addGroupField("verify_result");
        todayQuery.addSumField("verify_count");
        BizCountMap todayMap = statSumDomain.sum(EvidenceVerifyDO.class, (Long) null,
                BiStatRange.TODAY, todayQuery);

        long todayTotal = 0L;
        long todayPass = 0L;
        long todayBlocked = 0L;
        if (CollUtil.isNotEmpty(todayMap)) {
            for (Map<String, Object> row : todayMap) {
                long count = longValue(row.get("verify_count"));
                todayTotal += count;
                Integer result = intValue(row.get("verify_result"));
                if (isPass(result)) {
                    todayPass += count;
                } else if (isFail(result)) {
                    todayBlocked += count;
                }
            }
        }

        QuerySupport yesterdayQuery = new QuerySupport();
        yesterdayQuery.addSumField("verify_count");
        BizCountMap yesterdayMap = statSumDomain.sum(EvidenceVerifyDO.class, (Long) null,
                BiStatRange.YESTERDAY, yesterdayQuery);
        long yesterdayTotal = count(yesterdayMap, "verify_count");

        QuerySupport totalQuery = new QuerySupport();
        totalQuery.addField("verify_channel");
        totalQuery.addField("verify_result");
        totalQuery.addGroupField("verify_channel", "verify_result");
        totalQuery.addSumField("verify_count");
        BizCountMap totalMap = statSumDomain.sum(EvidenceVerifyDO.class, (Long) null,
                BiStatRange.TOTAL, totalQuery);

        long totalPass = 0L;
        long totalBlocked = 0L;
        long channelTotal = 0L;
        Map<Integer, Long> channelCounts = new HashMap<>();
        if (CollUtil.isNotEmpty(totalMap)) {
            for (Map<String, Object> row : totalMap) {
                long count = longValue(row.get("verify_count"));
                Integer result = intValue(row.get("verify_result"));
                if (isPass(result)) {
                    totalPass += count;
                } else if (isFail(result)) {
                    totalBlocked += count;
                }
                Integer channel = intValue(row.get("verify_channel"));
                if (channel != null) {
                    channelCounts.merge(channel, count, Long::sum);
                    channelTotal += count;
                }
            }
        }

        VerifyQueryStatRes res = new VerifyQueryStatRes();
        res.setTodayVerifyCount(todayTotal);
        res.setYesterdayVerifyCount(yesterdayTotal);
        res.setTodayBlockedCount(todayBlocked);
        res.setTotalBlockedCount(totalBlocked);
        res.setTodayPassRate(ratio(todayPass, todayPass + todayBlocked));
        res.setTotalPassRate(ratio(totalPass, totalPass + totalBlocked));
        res.setChannelDistribution(channelDistribution(channelCounts, channelTotal));
        return res;
    }

    /**
     * 核验渠道分布(累计口径)
     *
     * <p>同一渠道的多条结果行先按渠道合并; 占比分母为有渠道归属的核验次数,
     * 渠道为空的记录不进入列表, 避免把未知渠道混成一个展示项。</p>
     */
    private List<VerifyChannelItemRes> channelDistribution(Map<Integer, Long> channelCounts, long total) {
        List<Integer> channels = new ArrayList<>(channelCounts.keySet());
        channels.sort(Comparator.naturalOrder());
        List<VerifyChannelItemRes> list = new ArrayList<>(channels.size());
        for (Integer channel : channels) {
            VerifyChannelItemRes item = new VerifyChannelItemRes();
            item.setChannel(channel);
            EvidenceVerifyChannel channelEnum = EvidenceVerifyChannel.getByCode(channel);
            item.setChannelName(channelEnum == null ? null : channelEnum.getValue());
            long count = channelCounts.getOrDefault(channel, 0L);
            item.setCount(count);
            item.setRatio(ratio(count, total));
            list.add(item);
        }
        return list;
    }

    private boolean isPass(Integer result) {
        return EvidenceVerifyResult.getByCode(result) == EvidenceVerifyResult.PASS;
    }

    private boolean isFail(Integer result) {
        return EvidenceVerifyResult.getByCode(result) == EvidenceVerifyResult.FAIL;
    }

    /**
     * 读取聚合值
     *
     * <p>实时表与日表合并后 SUM 结果可能是 BigDecimal, 统一按原始数值转 long, 不走 Integer 截断</p>
     */
    private long count(BizCountMap countMap, String field) {        if (CollUtil.isEmpty(countMap)) {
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
