package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.MmtHomeMonthTrendDomain;
import com.newzkl.platform.plugin.bi.domain.support.MmtHomeMetrics;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.ChannelHomeDO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtHomeMonthTrendRes.DayItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MMT 首页月度趋势统计领域实现
 */
@Service
@RequiredArgsConstructor
public class MmtHomeMonthTrendDomainImpl implements MmtHomeMonthTrendDomain {

    private final BiStatSumDomain statSumDomain;

    @Override
    public MmtHomeMonthTrendRes monthTrend(MmtHomeScope scope, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalDate currentStart = today.withDayOfMonth(1);
        YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
        LocalDate previousStart = previousMonth.atDay(1);
        LocalDate previousEnd = previousMonth.atDay(Math.min(today.getDayOfMonth(), previousMonth.lengthOfMonth()));

        Map<LocalDate, Money> currentSettlement = initializeMoneyDays(currentStart, today);
        Map<LocalDate, Money> previousSettlement = initializeMoneyDays(previousStart, previousEnd);
        Map<LocalDate, Integer> currentOrders = initializeCountDays(currentStart, today);
        Map<LocalDate, Integer> previousOrders = initializeCountDays(previousStart, previousEnd);
        if (scope != null && !scope.isEmpty()) {
            loadSettlement(scope, previousStart, today, now, currentSettlement, previousSettlement);
            loadSalesOrders(previousStart, today, now, currentOrders, previousOrders);
        }

        MmtHomeMonthTrendRes res = new MmtHomeMonthTrendRes();
        res.setCurrentDays(toDayItems(currentStart, today, currentSettlement, currentOrders));
        res.setPreviousDays(toDayItems(previousStart, previousEnd, previousSettlement, previousOrders));

        Money currentSettlementTotal = sumMoney(currentSettlement);
        Money previousSettlementTotal = sumMoney(previousSettlement);
        res.getSettlementAmount().setCurrent(currentSettlementTotal);
        res.getSettlementAmount().setPrevious(previousSettlementTotal);
        res.getSettlementAmount().setChangePercent(MmtHomeMetrics.changePercent(
                currentSettlementTotal, previousSettlementTotal));

        int currentOrderTotal = sumCount(currentOrders);
        int previousOrderTotal = sumCount(previousOrders);
        res.getSalesOrderCount().setCurrent(currentOrderTotal);
        res.getSalesOrderCount().setPrevious(previousOrderTotal);
        res.getSalesOrderCount().setChangePercent(MmtHomeMetrics.changePercent(
                currentOrderTotal, previousOrderTotal));
        return res;
    }

    private void loadSettlement(MmtHomeScope scope, LocalDate previousStart, LocalDate today,
                                LocalDateTime now, Map<LocalDate, Money> currentSettlement,
                                Map<LocalDate, Money> previousSettlement) {
        if (scope == null || CollUtil.isEmpty(scope.getChannelIds())) {
            return;
        }
        Map<String, Object> filters = new HashMap<>();
        filters.put("event_type", BiEventType.CHANNEL_INCOME.name());
        filters.put("user_id", scope.getChannelIds());
        filters.put("member_order", true);
        QuerySupport query = new QuerySupport();
        query.addField("DATE_FORMAT(event_time, '%Y-%m-%d') AS stat_date");
        query.addSumField("income");
        query.addGroupField("DATE_FORMAT(event_time, '%Y-%m-%d')");
        BizCountMap map = statSumDomain.sumAcrossTablesByTime(ChannelHomeDO.class, filters,
                previousStart.atStartOfDay(), now, query);
        if (CollUtil.isEmpty(map)) {
            return;
        }
        for (Map<String, Object> row : map) {
            LocalDate date = parseDate(MmtHomeMetrics.strOf(row.get("stat_date")));
            if (date == null) {
                continue;
            }
            Money amount = MmtHomeMetrics.moneyOf(row.get("income"));
            if (currentSettlement.containsKey(date)) {
                currentSettlement.put(date, currentSettlement.get(date).add(amount));
            } else if (previousSettlement.containsKey(date)) {
                previousSettlement.put(date, previousSettlement.get(date).add(amount));
            }
        }
    }

    private void loadSalesOrders(LocalDate previousStart, LocalDate today, LocalDateTime now,
                                 Map<LocalDate, Integer> currentOrders, Map<LocalDate, Integer> previousOrders) {
        QuerySupport query = new QuerySupport();
        query.addField("fact_id");
        query.addField("MIN(DATE_FORMAT(event_time, '%Y-%m-%d')) AS first_date");
        query.addGroupField("fact_id");
        BizCountMap map = statSumDomain.sumAcrossTablesByTime(OverviewDO.class,
                Map.of("event_type", BiEventType.ORDER_PAY.name()),
                previousStart.atStartOfDay(), now, query);
        if (CollUtil.isEmpty(map)) {
            return;
        }
        for (Map<String, Object> row : map) {
            LocalDate date = parseDate(MmtHomeMetrics.strOf(row.get("first_date")));
            if (date == null) {
                continue;
            }
            if (currentOrders.containsKey(date)) {
                currentOrders.put(date, currentOrders.get(date) + 1);
            } else if (previousOrders.containsKey(date)) {
                previousOrders.put(date, previousOrders.get(date) + 1);
            }
        }
    }

    private Map<LocalDate, Money> initializeMoneyDays(LocalDate start, LocalDate end) {
        Map<LocalDate, Money> days = new LinkedHashMap<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            days.put(day, Money.ZERO);
        }
        return days;
    }

    private Map<LocalDate, Integer> initializeCountDays(LocalDate start, LocalDate end) {
        Map<LocalDate, Integer> days = new LinkedHashMap<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            days.put(day, 0);
        }
        return days;
    }

    private List<DayItem> toDayItems(LocalDate start, LocalDate end, Map<LocalDate, Money> settlements,
                                     Map<LocalDate, Integer> orders) {
        List<DayItem> days = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            DayItem item = new DayItem();
            item.setDate(day.toString());
            item.setSettlementAmount(settlements.getOrDefault(day, Money.ZERO));
            item.setSalesOrderCount(orders.getOrDefault(day, 0));
            days.add(item);
        }
        return days;
    }

    private Money sumMoney(Map<LocalDate, Money> values) {
        Money total = Money.ZERO;
        for (Money value : values.values()) {
            total = total.add(value);
        }
        return total;
    }

    private int sumCount(Map<LocalDate, Integer> values) {
        int total = 0;
        for (Integer value : values.values()) {
            total += value == null ? 0 : value;
        }
        return total;
    }

    private LocalDate parseDate(String date) {
        if (date == null || date.length() < 10) {
            return null;
        }
        return LocalDate.parse(date.substring(0, 10));
    }
}
