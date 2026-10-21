package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelTradeTrendDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 渠道商侧(channel)统计领域服务
 *
 * <p>按 client 维度划分: 本类只负责 {@code channel} 端宽表的维度查询。
 * 时间口径统一走 {@link BiStatSumDomain}: 实时宽表只留当天, 历史在日表。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelStatDomainImpl implements ChannelStatDomain {

    /** 星期标识 */
    private static final String[] WEEK_LABELS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private final BiStatSumDomain statSumDomain;

    /**
     * 渠道商 HOME 总览
     *
     * <p>宽表行是增量 delta, 必须按当前渠道商账号隔离: 不加条件会把所有渠道商的增量加成一个数；
     * 账号缺失时返回空结果而非"全体之和", 避免多主体数据串号</p>
     *
     * <p>取值口径: 当前值类字段(总订单金额/订单数)取 {@link BiStatRange#TOTAL}(实时+全量日表),
     * 今日(收益/支付金额/订单数)取 {@link BiStatRange#TODAY}(仅实时表), 昨日取昨天整天闭区间(历史在日表)。
     * 采购金余额/商品席位属钱包当前值指标, 不走宽表, 由接口实时获取。</p>
     */
    @Override
    public HomeOverviewRes home(ChannelHomeQuery query) {
        Long channelId = query.getUserId();
        if (channelId == null) {
            log.warn("[BI][channel] HOME 查询缺少渠道商账号(userId), 拒绝跨主体聚合");
            return new HomeOverviewRes();
        }
        HomeOverviewRes res = new HomeOverviewRes();

        // 当前值类(总订单金额/订单数): 实时(今天) + 全量日表
        ChannelHomeQuery totalQuery = new ChannelHomeQuery();
        totalQuery.addSumField("order_amount", "order_count");
        BizCountMap totalMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.TOTAL, totalQuery);
        if (totalMap != null) {
            ChannelHomeDO total = CollUtil.getFirst(totalMap.toList(ChannelHomeDO.class));
            if (total != null) {
                res.setTotalOrderAmount(total.getOrderAmount());
                res.setTotalOrderCount(total.getOrderCount());
            }
        }

        // 今日(收益/支付金额/订单数): 仅实时表; 支付金额=订单金额(order_amount)
        ChannelHomeQuery todayQuery = new ChannelHomeQuery();
        todayQuery.addSumField("income", "order_amount", "order_count");
        BizCountMap todayMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.TODAY, todayQuery);
        if (todayMap != null) {
            ChannelHomeDO today = CollUtil.getFirst(todayMap.toList(ChannelHomeDO.class));
            if (today != null) {
                res.setTodayIncome(today.getIncome());
                res.setTodayPayAmount(today.getOrderAmount());
                res.setTodayOrderCount(today.getOrderCount());
            }
        }

        // 昨日(收益/支付金额/订单数): BiStatRange.YESTERDAY = 仅日表 biz_date = 昨天; 支付金额=订单金额
        ChannelHomeQuery yesterdayQuery = new ChannelHomeQuery();
        yesterdayQuery.addSumField("income", "order_amount", "order_count");
        BizCountMap yesterdayMap = statSumDomain.sum(ChannelHomeDO.class, channelId, BiStatRange.YESTERDAY,
                yesterdayQuery);
        if (yesterdayMap != null) {
            ChannelHomeDO yesterdayDo = CollUtil.getFirst(yesterdayMap.toList(ChannelHomeDO.class));
            if (yesterdayDo != null) {
                res.setYesterdayIncome(yesterdayDo.getIncome());
                res.setYesterdayPayAmount(yesterdayDo.getOrderAmount());
                res.setYesterdayOrderCount(yesterdayDo.getOrderCount());
            }
        }
        return res;
    }

    /** 渠道商本周交易走势(周一~周日, 逐日销售额/订单数) */
    @Override
    public List<TradeTrendItemRes> weekTrend(ChannelHomeQuery query) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        List<TradeTrendItemRes> list = trend(monday, sunday, query);
        for (TradeTrendItemRes item : list) {
            item.setLabel(dayOfWeekLabel(item.getLabel()));
        }
        return list;
    }

    /** 渠道商本月交易走势(1~N 日, 逐日销售额/订单数, N = 今天) */
    @Override
    public List<TradeTrendItemRes> monthTrend(ChannelHomeQuery query) {
        LocalDate today = LocalDate.now();
        LocalDate first = today.withDayOfMonth(1);
        List<TradeTrendItemRes> list = trend(first, today, query);
        for (TradeTrendItemRes item : list) {
            item.setLabel(dayOfMonthLabel(item.getLabel()));
        }
        return list;
    }

    /**
     * 交易走势通用聚合: 区间内逐日销售额/订单数
     *
     * <p>宽表只落有交易的日期, 且实时表与日表合并后顺序不可靠; 故按完整日期序列重建结果,
     * 无交易的日期补 0, 保证折线图点位连续且与日期一一对应</p>
     *
     * @param start 起始日(含)
     * @param end   结束日(含)
     * @return 逐日聚合(日期→销售额/订单数), 账号缺失返回空列表
     */
    private List<TradeTrendItemRes> trend(LocalDate start, LocalDate end, ChannelHomeQuery query) {
        Long channelId = query.getUserId();
        if (channelId == null) {
            log.warn("[BI][channel] 交易走势查询缺少渠道商账号(userId), 拒绝跨主体聚合");
            return new ArrayList<>();
        }
        ChannelHomeQuery q = new ChannelHomeQuery();
        q.addField("trend_date");
        q.addSumField("sales_amount", "order_count");
        q.addGroupField("trend_date");
        BizCountMap map = statSumDomain.sum(ChannelTradeTrendDO.class, channelId,
                toDateTime(start.atStartOfDay()), toDateTime(end.atTime(23, 59, 59)), q);

        Map<String, ChannelTradeTrendDO> rowsByDate = new HashMap<>();
        if (map != null) {
            for (ChannelTradeTrendDO row : map.toList(ChannelTradeTrendDO.class)) {
                if (row.getTrendDate() != null) {
                    rowsByDate.put(row.getTrendDate(), row);
                }
            }
        }

        List<TradeTrendItemRes> list = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            String date = day.toString();
            ChannelTradeTrendDO row = rowsByDate.get(date);
            TradeTrendItemRes item = new TradeTrendItemRes();
            item.setLabel(date);
            item.setSalesAmount(row == null || row.getSalesAmount() == null ? Money.ZERO : row.getSalesAmount());
            item.setOrderCount(row == null || row.getOrderCount() == null ? 0 : row.getOrderCount());
            list.add(item);
        }
        return list;
    }

    /** 周标识: 趋势日(yyyy-MM-dd) → 周一~周日 */
    private String dayOfWeekLabel(String trendDate) {
        if (trendDate == null) {
            return null;
        }
        DayOfWeek dow = LocalDate.parse(trendDate).getDayOfWeek();
        return WEEK_LABELS[dow.getValue() - 1];
    }

    /** 月标识: 趋势日(yyyy-MM-dd) → N 日 */
    private String dayOfMonthLabel(String trendDate) {
        if (trendDate == null) {
            return null;
        }
        return LocalDate.parse(trendDate).getDayOfMonth() + "日";
    }

    /** LocalDateTime → hutool DateTime(经 {@code Date} 桥接, 兼容任意 hutool 版本) */
    private DateTime toDateTime(LocalDateTime localDateTime) {
        return DateTime.of(Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()));
    }
}