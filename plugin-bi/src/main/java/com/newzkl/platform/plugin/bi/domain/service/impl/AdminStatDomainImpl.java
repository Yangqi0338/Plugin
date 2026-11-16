package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseQueryWrapper;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatDayRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.StatRealtimeRepository;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitPvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.LearningVisitUvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.MonthSummaryDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.AiOverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.TradeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.LearningVisitTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 平台侧(admin)统计领域服务
 *
 * <p>按 client 维度划分: 本类只负责 {@code admin} 端宽表的维度查询。
 * Application 组装 Query 传入, domain 按 Query 分表(实时/日)调 Repository 组装 Res 返回;
 * 查询字段通过 QuerySupport.addSumField 声明, 聚合结果用 BizCountMap 承载
 * 平台仅保留首页三查询: 实时概况 / 近7日趋势 / 本月累计。</p>
 */
@Service
@RequiredArgsConstructor
public class AdminStatDomainImpl implements AdminStatDomain {

    private final StatRealtimeRepository realtimeRepo;
    private final StatDayRepository dayRepo;
    private final BiStatSumDomain biStatSumDomain;
    /** 运行中的生成类模型数(概览「智能体数量」口径) */
    private final AiModelConfigApi modelConfigApi;

    // ==================== 实时概况 ====================

    /** 今日(实时表) + 昨日(日表) 实时概况 */
    @Override
    public HomeOverviewRes homeOverview(AdminHomeOverviewQuery query) {
        DateTime startTime = query.getStartTime();
        DateTime yesterday = startTime.offsetNew(DateField.DAY_OF_YEAR, -1);
        query.addSumField("gmv", "pay_amount", "pay_order_count", "order_count", "member_count",
                "new_goods_count", "evidence_count");

        HomeOverviewRes overviewVO = new HomeOverviewRes();
        BizCountMap todayCountMap = realtimeRepo.sum(OverviewDO.class, new LambdaQueryWrapper<>(), query);
        fillToday(overviewVO, todayCountMap == null ? null
                : CollUtil.getFirst(todayCountMap.toList(OverviewDO.class)));

        QueryWrapper<OverviewDO> queryWrapper = new BaseQueryWrapper<OverviewDO>()
                .between("biz_date", yesterday, startTime);
        BizCountMap yesterdayCountMap = dayRepo.sum(OverviewDO.class, queryWrapper, query);
        fillYesterday(overviewVO, yesterdayCountMap == null ? null
                : CollUtil.getFirst(yesterdayCountMap.toList(OverviewDO.class)));
        return overviewVO;
    }

    /**
     * 今日指标映射(宽表 -> today* 出参)
     *
     * <p>出参与宽表字段不同名(带 today 前缀), 故显式赋值</p>
     */
    private void fillToday(HomeOverviewRes res, OverviewDO today) {
        if (today == null) {
            return;
        }
        res.setTodayGmv(today.getGmv());
        res.setTodayPayAmount(today.getPayAmount());
        res.setTodayPayOrderCount(today.getPayOrderCount());
        res.setTodayOrderCount(today.getOrderCount());
        res.setTodayMemberCount(today.getMemberCount());
        res.setTodayEvidenceCount(today.getEvidenceCount());
        res.setTodayNewGoodsCount(today.getNewGoodsCount());
    }

    /** 昨日指标映射(日表业务日期 = 昨日 -> yesterday* 出参) */
    private void fillYesterday(HomeOverviewRes res, OverviewDO yesterdayData) {
        if (yesterdayData == null) {
            return;
        }
        res.setYesterdayGmv(yesterdayData.getGmv());
        res.setYesterdayPayAmount(yesterdayData.getPayAmount());
        res.setYesterdayPayOrderCount(yesterdayData.getPayOrderCount());
        res.setYesterdayOrderCount(yesterdayData.getOrderCount());
        res.setYesterdayMemberCount(yesterdayData.getMemberCount());
        res.setYesterdayEvidenceCount(yesterdayData.getEvidenceCount());
        res.setYesterdayNewGoodsCount(yesterdayData.getNewGoodsCount());
    }

    // ==================== 近7日趋势 ====================

    /** 近7日 GMV + 上链量趋势(折线图列表): 历史日走日表, 今天走实时表 */
    @Override
    public List<HomeTrendItemRes> homeTrend(AdminHomeTradeQuery query) {
        DateTime startTime = query.getStartTime();
        DateTime endTime = query.getEndTime() == null ? DateUtil.date() : query.getEndTime();

        List<HomeTrendItemRes> list = new ArrayList<>();
        DateTime day = DateUtil.beginOfDay(startTime);
        while (!day.isAfter(endTime)) {
            AdminHomeTradeQuery dayQuery = new AdminHomeTradeQuery();
            dayQuery.addSumField("amount", "on_chain_count");

            BizCountMap map;
            if (DateUtil.beginOfDay(day).isBefore(DateUtil.beginOfDay(DateUtil.date()))) {
                QueryWrapper<TradeDO> wrapper = new BaseQueryWrapper<TradeDO>()
                        .between("biz_date", day, DateUtil.endOfDay(day));
                map = dayRepo.sum(TradeDO.class, wrapper, dayQuery);
            } else {
                map = realtimeRepo.sum(TradeDO.class, new LambdaQueryWrapper<>(), dayQuery);
            }
            TradeDO tradeDO = map == null ? null : CollUtil.getFirst(map.toList(TradeDO.class));

            HomeTrendItemRes item = new HomeTrendItemRes();
            item.setDate(DateUtil.format(day, "MM-dd"));
            item.setGmv(tradeDO == null ? null : tradeDO.getAmount());
            item.setOnChainCount(tradeDO == null || tradeDO.getOnChainCount() == null ? 0 : tradeDO.getOnChainCount());
            list.add(item);

            day = day.offset(DateField.DAY_OF_YEAR, 1);
        }
        return list;
    }

    // ==================== 本月累计 ====================

    /** 本月累计(实时表今天 + 日表本月): GMV/订单数/退款/新增会员/新入驻 */
    @Override
    public MonthSummaryRes monthSummary(AdminMonthSummaryQuery query) {
        query.addSumField("gmv", "order_count", "refund_amount", "member_count", "new_enter_count");
        // 统一走 BiStatSumDomain 的 MONTH 口径: 实时(今天) + 日表(biz_date 本月)
        BizCountMap countMap = biStatSumDomain.sum(MonthSummaryDO.class, (Long) null, BiStatRange.MONTH, query);
        MonthSummaryDO month = countMap == null ? null
                : CollUtil.getFirst(countMap.toList(MonthSummaryDO.class));

        MonthSummaryRes res = new MonthSummaryRes();
        res.setMonthGmv(month == null || month.getGmv() == null ? Money.ZERO : month.getGmv());
        res.setMonthOrderCount(month == null ? null : month.getOrderCount());
        res.setMonthRefundAmount(month == null || month.getRefundAmount() == null
                ? Money.ZERO : month.getRefundAmount());
        res.setMonthMemberCount(month == null ? null : month.getMemberCount());
        res.setMonthNewEnterCount(month == null ? null : month.getNewEnterCount());
        return res;
    }

    // ==================== AI 智能中心 ====================

    /** 概览: 智能体数量取运行中生成模型数, 累计值实时表 + 全量日表, 无数据返回 0 */
    @Override
    public AiOverviewRes aiOverview(AiOverviewQuery query) {
        query.addSumField("call_count", "content_count");
        BizCountMap countMap = biStatSumDomain.sum(AiOverviewDO.class, (Long) null, BiStatRange.TOTAL, query);
        AiOverviewDO aiOverview = countMap == null ? null
                : CollUtil.getFirst(countMap.toList(AiOverviewDO.class));

        AiOverviewRes res = new AiOverviewRes();
        res.setAgentCount(modelConfigApi.runningGenerationModelCount());
        res.setCallCount(aiOverview == null || aiOverview.getCallCount() == null ? 0 : aiOverview.getCallCount());
        res.setContentCount(aiOverview == null || aiOverview.getContentCount() == null
                ? 0 : aiOverview.getContentCount());
        return res;
    }

    /** 今日调用次数: 仅实时表当日数据, 无数据返回 0 */
    @Override
    public AiTodayCallCountRes todayCallCount(AiOverviewQuery query) {
        query.addSumField("call_count");
        BizCountMap countMap = biStatSumDomain.sum(AiOverviewDO.class, (Long) null, BiStatRange.TODAY, query);
        AiOverviewDO aiOverview = countMap == null ? null
                : CollUtil.getFirst(countMap.toList(AiOverviewDO.class));

        AiTodayCallCountRes res = new AiTodayCallCountRes();
        res.setCallCount(aiOverview == null || aiOverview.getCallCount() == null ? 0 : aiOverview.getCallCount());
        return res;
    }

    // ==================== 学习中心访问统计 ====================

    /**
     * 学习中心今日访问概况: PV = 实时表 SUM(pv_count), UV = 实时表按账号去重
     *
     * <p>UV 为 distinct 口径(COUNT(DISTINCT account_id)), 不以 UV 行数近似; 今日数据只在实时表
     * (UV 行业务键含统计日, 归档后由日表承载历史)</p>
     */
    @Override
    public LearningVisitOverviewRes learningVisitOverview() {
        QuerySupport pvQuery = new QuerySupport();
        pvQuery.addSumField("pv_count");
        BizCountMap pvMap = biStatSumDomain.sum(LearningVisitPvDO.class, (Long) null, BiStatRange.TODAY, pvQuery);

        QuerySupport uvQuery = new QuerySupport();
        uvQuery.addField("COUNT(DISTINCT account_id) AS uv_count");
        BizCountMap uvMap = biStatSumDomain.sum(LearningVisitUvDO.class, (Long) null, BiStatRange.TODAY, uvQuery);

        LearningVisitOverviewRes res = new LearningVisitOverviewRes();
        res.setPv(countValue(pvMap, "pv_count"));
        res.setUv(countValue(uvMap, "uv_count"));
        return res;
    }

    /**
     * 学习内容访问趋势(按天): 历史日走日表(biz_date), 今天走实时表(event_time)
     *
     * <p>按天逐日查询, 顺序与补 0 由本方法保证(折线连续); UV 单日按账号去重,
     * 跨天合计 ≠ 区间 UV, 区间 UV 需另行全局去重统计</p>
     */
    @Override
    public List<LearningVisitTrendItemRes> learningVisitTrend(LocalDate start, LocalDate end) {
        LocalDate today = LocalDate.now();
        List<LearningVisitTrendItemRes> list = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            LearningVisitTrendItemRes item = new LearningVisitTrendItemRes();
            item.setDate(day.toString());
            item.setPv(dayPv(day, today));
            item.setUv(dayUv(day, today));
            list.add(item);
        }
        return list;
    }

    /** 单日 PV: 今天走实时表 SUM(pv_count), 历史日走日表(biz_date = 当日) */
    private Long dayPv(LocalDate day, LocalDate today) {
        QuerySupport query = new QuerySupport();
        query.addSumField("pv_count");
        if (day.isEqual(today)) {
            return countValue(realtimeRepo.sum(LearningVisitPvDO.class, new LambdaQueryWrapper<>(), query),
                    "pv_count");
        }
        QueryWrapper<LearningVisitPvDO> wrapper = new BaseQueryWrapper<LearningVisitPvDO>()
                .between("biz_date", day, day);
        return countValue(dayRepo.sum(LearningVisitPvDO.class, wrapper, query), "pv_count");
    }

    /** 单日 UV: 今天走实时表, 历史日走日表, 均按账号去重 */
    private Long dayUv(LocalDate day, LocalDate today) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT account_id) AS uv_count");
        if (day.isEqual(today)) {
            return countValue(realtimeRepo.sum(LearningVisitUvDO.class, new LambdaQueryWrapper<>(), query),
                    "uv_count");
        }
        QueryWrapper<LearningVisitUvDO> wrapper = new BaseQueryWrapper<LearningVisitUvDO>()
                .between("biz_date", day, day);
        return countValue(dayRepo.sum(LearningVisitUvDO.class, wrapper, query), "uv_count");
    }

    /**
     * 聚合结果行取数值(缺失/空行按 0 计)
     *
     * <p>聚合走 {@code resultType=map}, 数值列以 BigDecimal/Long 等数字类型返回,
     * 统一转 Long; 无数据(空表聚合)时仓储返回 null, 按 0 计</p>
     */
    private Long countValue(BizCountMap map, String key) {
        if (CollUtil.isEmpty(map)) {
            return 0L;
        }
        Object value = map.getFirst().get(key);
        return value == null ? 0L : new BigDecimal(value.toString()).longValue();
    }
}