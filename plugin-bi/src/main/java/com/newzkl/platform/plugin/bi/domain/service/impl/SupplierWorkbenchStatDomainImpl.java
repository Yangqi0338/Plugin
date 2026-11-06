package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierWorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.GoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SettlementDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.dto.SupplierCurrentValueInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierSpuBrief;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import com.newzkl.platform.plugin.bi.model.res.supplier.*;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes.SupplierDailySalesItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes.TradeMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes.TrafficMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes.TrendPoint;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;

/**
 * 供应商工作台统计领域实现
 *
 * <p>宽表行是增量 delta, 查询侧按范围 SUM/COUNT 还原; 实时表与日表按业务日分组后应用层补 0、重排、分页</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierWorkbenchStatDomainImpl implements SupplierWorkbenchStatDomain {

    private static final int TOP_N = 5;
    private static final int MAX_DAYS = 30;

    private final BiStatSumDomain statSumDomain;

    private final SupplierCurrentValueApi currentValueApi;

    private final SupplierGoodsApi supplierGoodsApi;

    @Override
    public SupplierWorkbenchOverviewRes overview(Long supplierId, SupplierOverviewPeriod period) {
        SupplierOverviewPeriod safePeriod = period == null ? SupplierOverviewPeriod.TODAY : period;
        SupplierWorkbenchOverviewRes res = new SupplierWorkbenchOverviewRes();
        res.setPeriod(safePeriod);
        if (supplierId == null) {
            log.warn("[BI][supplier] 工作台总览缺少供应商账号, fail-closed");
            return res;
        }
        LocalDate today = LocalDate.now();
        int days = safePeriod.getDays();
        LocalDate currentStart = today.minusDays(days - 1L);
        LocalDate previousEnd = currentStart.minusDays(1L);
        LocalDate previousStart = previousEnd.minusDays(days - 1L);
        res.setCurrentTrade(tradeMetrics(supplierId, currentStart, today));
        res.setPreviousTrade(tradeMetrics(supplierId, previousStart, previousEnd));
        res.setCurrentTraffic(trafficMetrics(supplierId, currentStart, today));
        res.setPreviousTraffic(trafficMetrics(supplierId, previousStart, previousEnd));
        res.getCurrentTrade().setPayConversionRate(percentage(
                res.getCurrentTrade().getBuyerCount(), res.getCurrentTraffic().getVisitorCount()));
        res.getPreviousTrade().setPayConversionRate(percentage(
                res.getPreviousTrade().getBuyerCount(), res.getPreviousTraffic().getVisitorCount()));
        return res;
    }

    @Override
    public SupplierWorkbenchCurrentRes currentMetrics(Long supplierId) {
        SupplierWorkbenchCurrentRes res = new SupplierWorkbenchCurrentRes();
        if (supplierId == null) {
            log.warn("[BI][supplier] 工作台当前值缺少供应商账号, fail-closed");
            return res;
        }
        SupplierCurrentValueInfo current = currentValueApi.current(supplierId);
        res.setOnShelfSkuCount(current.getOnShelfSkuCount());
        res.setPendingAuditSkuCount(current.getPendingAuditSkuCount());
        res.setDistributedMarketCount(current.getDistributedMarketCount());
        res.setCoveredChannelCount(current.getCoveredChannelCount());
        res.setDepositAmount(current.getDepositAmount());
        res.setSeatUsed(current.getSeatUsed());
        res.setSeatTotal(current.getSeatTotal());
        return res;
    }

    @Override
    public SupplierWorkbenchTrendRes trend(Long supplierId) {
        SupplierWorkbenchTrendRes res = new SupplierWorkbenchTrendRes();
        if (supplierId == null) {
            log.warn("[BI][supplier] 工作台趋势缺少供应商账号, fail-closed");
            return res;
        }
        LocalDate today = LocalDate.now();
        LocalDate currentStart = today.withDayOfMonth(1);
        YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
        LocalDate previousStart = previousMonth.atDay(1);
        LocalDate previousEnd = previousMonth.atDay(Math.min(today.getDayOfMonth(), previousMonth.lengthOfMonth()));

        List<TrendPoint> currentSettle = settlementSeries(supplierId, currentStart, today);
        List<TrendPoint> previousSettle = settlementSeries(supplierId, previousStart, previousEnd);
        res.getSettlement().setCurrentMonth(currentSettle);
        res.getSettlement().setPreviousMonth(previousSettle);
        res.getSettlement().setCurrentTotal(sumAmount(currentSettle));
        res.getSettlement().setPreviousTotal(sumAmount(previousSettle));
        res.getSettlement().setMomRatio(ratio(res.getSettlement().getCurrentTotal().getAmount(),
                res.getSettlement().getPreviousTotal().getAmount()));

        List<TrendPoint> currentOrders = supplyOrderSeries(supplierId, currentStart, today);
        List<TrendPoint> previousOrders = supplyOrderSeries(supplierId, previousStart, previousEnd);
        res.getSupplyOrder().setCurrentMonth(currentOrders);
        res.getSupplyOrder().setPreviousMonth(previousOrders);
        res.getSupplyOrder().setCurrentCount(sumCount(currentOrders));
        res.getSupplyOrder().setPreviousCount(sumCount(previousOrders));
        res.getSupplyOrder().setMomRatio(ratio(sumCount(currentOrders), sumCount(previousOrders)));
        return res;
    }

    @Override
    public List<SupplierGoodsSalesTopItemRes> goodsSalesTop(Long supplierId, int days) {
        if (supplierId == null) {
            log.warn("[BI][supplier] TOP5 缺少供应商账号, fail-closed");
            return new ArrayList<>();
        }
        int safeDays = days == MAX_DAYS ? MAX_DAYS : 7;
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(safeDays - 1L);

        QuerySupport query = new QuerySupport();
        query.addField("spu_id");
        query.addSumField("sale_qty", "sale_amount");
        query.addField("COUNT(DISTINCT supplier_order_id) AS order_count");
        query.addGroupField("spu_id");
        BizCountMap map = statSumDomain.sum(GoodsSalesDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_GOODS_SALE),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return new ArrayList<>();
        }
        List<SpuAgg> rows = new ArrayList<>();
        BigDecimal totalQty = BigDecimal.ZERO;
        for (Map<String, Object> row : map) {
            Object spuIdObj = row.get("spu_id");
            if (spuIdObj == null) {
                continue;
            }
            SpuAgg agg = new SpuAgg();
            agg.spuId = toLong(spuIdObj);
            agg.salesQty = toDecimal(row.get("sale_qty"));
            agg.salesAmount = toMoney(row.get("sale_amount"));
            agg.orderCount = toInt(row.get("order_count"));
            rows.add(agg);
            totalQty = totalQty.add(agg.salesQty);
        }
        rows.sort((a, b) -> {
            int cmp = b.salesQty.compareTo(a.salesQty);
            return cmp != 0 ? cmp : b.salesAmount.getAmount().compareTo(a.salesAmount.getAmount());
        });
        List<SpuAgg> top = rows.stream().limit(TOP_N).toList();
        Map<Long, SupplierSpuBrief> briefs = supplierGoodsApi.spuBriefs(
                top.stream().map(row -> row.spuId).toList());
        List<SupplierGoodsSalesTopItemRes> result = new ArrayList<>(top.size());
        for (int i = 0; i < top.size(); i++) {
            SpuAgg agg = top.get(i);
            SupplierGoodsSalesTopItemRes item = new SupplierGoodsSalesTopItemRes();
            item.setRank(i + 1);
            item.setSpuId(agg.spuId);
            SupplierSpuBrief brief = briefs.get(agg.spuId);
            if (brief != null) {
                item.setSpuName(brief.getSpuName());
                item.setSpuImg(brief.getSpuImg());
            }
            item.setSalesQty(agg.salesQty);
            item.setOrderCount(agg.orderCount);
            item.setSalesAmount(agg.salesAmount);
            item.setRatio(percentage(agg.salesQty, totalQty));
            result.add(item);
        }
        return result;
    }

    @Override
    public SupplierDailySalesRes dailySales(Long supplierId, int days, int pageNo, int pageSize) {
        SupplierDailySalesRes res = new SupplierDailySalesRes();
        if (supplierId == null) {
            log.warn("[BI][supplier] 每日销售数据缺少供应商账号, fail-closed");
            return res;
        }
        int safeDays = days == MAX_DAYS ? MAX_DAYS : 7;
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(safeDays - 1L);
        Map<String, SupplierDailySalesItemRes> byDate = new LinkedHashMap<>();

        QuerySupport goodsQuery = new QuerySupport();
        goodsQuery.addField("stat_date");
        goodsQuery.addSumField("sale_qty", "sale_amount");
        goodsQuery.addField("COUNT(DISTINCT spu_id) AS spu_count");
        goodsQuery.addField("COUNT(DISTINCT brand_id) AS brand_count");
        goodsQuery.addGroupField("stat_date");
        BizCountMap goodsMap = statSumDomain.sum(GoodsSalesDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_GOODS_SALE),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), goodsQuery);
        if (CollUtil.isNotEmpty(goodsMap)) {
            for (Map<String, Object> row : goodsMap) {
                String date = toStr(row.get("stat_date"));
                if (date == null) {
                    continue;
                }
                SupplierDailySalesItemRes item = new SupplierDailySalesItemRes();
                item.setDate(date);
                item.setSalesQty(toDecimal(row.get("sale_qty")));
                item.setSalesAmount(toMoney(row.get("sale_amount")));
                item.setSpuCount(toInt(row.get("spu_count")));
                item.setBrandCount(toInt(row.get("brand_count")));
                byDate.put(date, item);
            }
        }

        QuerySupport tradeQuery = new QuerySupport();
        tradeQuery.addField("stat_date");
        tradeQuery.addSumField("pay_order_count");
        tradeQuery.addField("COUNT(DISTINCT channel_id) AS channel_count");
        tradeQuery.addGroupField("stat_date");
        BizCountMap tradeMap = statSumDomain.sum(TradeDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_TRADE_PAY),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), tradeQuery);
        if (CollUtil.isNotEmpty(tradeMap)) {
            for (Map<String, Object> row : tradeMap) {
                String date = toStr(row.get("stat_date"));
                if (date == null) {
                    continue;
                }
                SupplierDailySalesItemRes item = byDate.computeIfAbsent(date, key -> {
                    SupplierDailySalesItemRes created = new SupplierDailySalesItemRes();
                    created.setDate(key);
                    return created;
                });
                item.setOrderCount(toInt(row.get("pay_order_count")));
                item.setChannelCount(toInt(row.get("channel_count")));
            }
        }

        QuerySupport refundQuery = new QuerySupport();
        refundQuery.addField("stat_date");
        refundQuery.addSumField("refund_amount");
        refundQuery.addField("COUNT(DISTINCT supplier_order_id) AS refund_order_count");
        refundQuery.addGroupField("stat_date");
        BizCountMap refundMap = statSumDomain.sum(TradeDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_TRADE_REFUND),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), refundQuery);
        if (CollUtil.isNotEmpty(refundMap)) {
            for (Map<String, Object> row : refundMap) {
                String date = toStr(row.get("stat_date"));
                if (date == null) {
                    continue;
                }
                SupplierDailySalesItemRes item = byDate.computeIfAbsent(date, key -> {
                    SupplierDailySalesItemRes created = new SupplierDailySalesItemRes();
                    created.setDate(key);
                    return created;
                });
                item.setRefundAmount(toMoney(row.get("refund_amount")));
                item.setRefundOrderCount(toInt(row.get("refund_order_count")));
            }
        }

        List<SupplierDailySalesItemRes> all = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            String date = day.toString();
            SupplierDailySalesItemRes item = byDate.get(date);
            if (item == null) {
                item = new SupplierDailySalesItemRes();
                item.setDate(date);
            }
            if (item.getOrderCount() > 0) {
                item.setAvgOrderAmount(item.getSalesAmount().divide(item.getOrderCount()));
            }
            all.add(item);
        }
        all.sort((a, b) -> b.getDate().compareTo(a.getDate()));

        int safePageNo = Math.max(1, pageNo);
        int safePageSize = pageSize < 1 || pageSize > 100 ? 10 : pageSize;
        int from = Math.min((safePageNo - 1) * safePageSize, all.size());
        int to = Math.min(from + safePageSize, all.size());
        res.setTotal((long) all.size());
        res.setList(new ArrayList<>(all.subList(from, to)));
        return res;
    }

    // ==================== 私有 ====================

    private TradeMetrics tradeMetrics(Long supplierId, LocalDate start, LocalDate end) {
        TradeMetrics metrics = new TradeMetrics();
        QuerySupport payQuery = new QuerySupport();
        payQuery.addSumField("pay_amount", "pay_order_count");
        BizCountMap payMap = statSumDomain.sumAcrossTables(TradeDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_TRADE_PAY),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), payQuery);
        if (CollUtil.isNotEmpty(payMap)) {
            Map<String, Object> row = payMap.getFirst();
            metrics.setPayAmount(toMoney(row.get("pay_amount")));
            metrics.setPayOrderCount(toInt(row.get("pay_order_count")));
        }

        QuerySupport refundQuery = new QuerySupport();
        refundQuery.addSumField("refund_amount");
        refundQuery.addField("COUNT(DISTINCT supplier_order_id) AS refund_order_count");
        BizCountMap refundMap = statSumDomain.sumAcrossTables(TradeDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_TRADE_REFUND),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), refundQuery);
        if (CollUtil.isNotEmpty(refundMap)) {
            Map<String, Object> row = refundMap.getFirst();
            metrics.setRefundAmount(toMoney(row.get("refund_amount")));
            metrics.setRefundOrderCount(toInt(row.get("refund_order_count")));
        }
        metrics.setBuyerCount(uvCount(supplierId, BiEventType.SUPPLIER_UV_PAY_BUYER, start, end));
        return metrics;
    }

    private TrafficMetrics trafficMetrics(Long supplierId, LocalDate start, LocalDate end) {
        TrafficMetrics metrics = new TrafficMetrics();
        metrics.setVisitorCount(uvCount(supplierId, BiEventType.SUPPLIER_UV_VISIT, start, end));
        return metrics;
    }

    /**
     * 周期内按对象全局去重
     *
     * <p>实时表与日表合并成单一集合后 COUNT(DISTINCT object_id), 不能两张表各自去重后相加</p>
     */
    private int uvCount(Long supplierId, BiEventType eventType, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT object_id) AS uv_count");
        BizCountMap map = statSumDomain.sumAcrossTables(UvDO.class,
                dimFilters(supplierId, eventType),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0;
        }
        return toInt(map.getFirst().get("uv_count"));
    }

    private List<TrendPoint> settlementSeries(Long supplierId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("stat_date");
        query.addSumField("settle_amount");
        query.addGroupField("stat_date");
        BizCountMap map = statSumDomain.sum(SettlementDO.class, supplierId,
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        Map<String, Money> byDate = new HashMap<>();
        if (CollUtil.isNotEmpty(map)) {
            for (Map<String, Object> row : map) {
                String date = toStr(row.get("stat_date"));
                if (date != null) {
                    byDate.put(date, toMoney(row.get("settle_amount")));
                }
            }
        }
        return fillSeries(start, end, byDate, true);
    }

    private List<TrendPoint> supplyOrderSeries(Long supplierId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("stat_date");
        query.addField("COUNT(DISTINCT supplier_order_id) AS order_count");
        query.addGroupField("stat_date");
        BizCountMap map = statSumDomain.sum(TradeDO.class,
                dimFilters(supplierId, BiEventType.SUPPLIER_TRADE_DELIVER),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        Map<String, Money> byDate = new HashMap<>();
        if (CollUtil.isNotEmpty(map)) {
            for (Map<String, Object> row : map) {
                String date = toStr(row.get("stat_date"));
                if (date != null) {
                    byDate.put(date, Money.of(toInt(row.get("order_count"))));
                }
            }
        }
        return fillSeries(start, end, byDate, false);
    }

    private List<TrendPoint> fillSeries(LocalDate start, LocalDate end, Map<String, Money> byDate,
                                        boolean amountSeries) {
        List<TrendPoint> list = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            String date = day.toString();
            Money value = byDate.getOrDefault(date, Money.ZERO);
            TrendPoint point = new TrendPoint();
            point.setDate(date);
            if (amountSeries) {
                point.setAmount(value);
            } else {
                point.setCount(Math.toIntExact(value.getCent()));
            }
            list.add(point);
        }
        return list;
    }

    private Money sumAmount(List<TrendPoint> points) {
        Money total = Money.ZERO;
        for (TrendPoint point : points) {
            total = Money.add(total, point.getAmount());
        }
        return total;
    }

    private long sumCount(List<TrendPoint> points) {
        long total = 0L;
        for (TrendPoint point : points) {
            total += point.getCount() == null ? 0 : point.getCount();
        }
        return total;
    }

    private Map<String, Object> dimFilters(Long supplierId, BiEventType eventType) {
        Map<String, Object> filters = new HashMap<>();
        filters.put("user_id", supplierId);
        filters.put("event_type", eventType.name());
        return filters;
    }

    private DateTime toDateTime(LocalDate date) {
        return toDateTime(date.atStartOfDay());
    }

    private DateTime toDateTime(java.time.LocalDateTime time) {
        return new DateTime(Date.from(time.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private BigDecimal ratio(BigDecimal today, BigDecimal yesterday) {
        if (yesterday == null || yesterday.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return today.subtract(yesterday).divide(yesterday, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP);
    }

    private BigDecimal ratio(Integer today, Integer yesterday) {
        return ratio(BigDecimal.valueOf(today == null ? 0 : today),
                BigDecimal.valueOf(yesterday == null ? 0 : yesterday));
    }

    private BigDecimal ratio(long today, long yesterday) {
        return ratio(BigDecimal.valueOf(today), BigDecimal.valueOf(yesterday));
    }

    private BigDecimal percentage(Integer part, Integer total) {
        return percentage(BigDecimal.valueOf(part == null ? 0 : part),
                BigDecimal.valueOf(total == null ? 0 : total));
    }

    private BigDecimal percentage(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return part.divide(total, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
    }

    private Money toMoney(Object value) {
        if (value instanceof Money money) {
            return money;
        }
        if (value instanceof Number number) {
            return Money.of(number.longValue());
        }
        return Money.ZERO;
    }

    private BigDecimal toDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }

    private long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private String toStr(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static class SpuAgg {
        private Long spuId;
        private BigDecimal salesQty;
        private Money salesAmount;
        private Integer orderCount;
    }
}
