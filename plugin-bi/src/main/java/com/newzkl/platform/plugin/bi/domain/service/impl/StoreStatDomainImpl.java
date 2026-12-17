package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.repository.ChannelDatasetRecordRepository;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.StoreStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreFlowDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.TradeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.model.dto.ChannelDatasetStatsDTO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes.FlowDynamic;
import com.newzkl.platform.plugin.bi.model.res.store.StoreDataflowRes.Metric;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeOverviewRes.TradeMetrics;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes;
import com.newzkl.platform.plugin.bi.model.res.store.StoreHomeTrendRes.TrendPoint;
import com.newzkl.platform.plugin.bi.model.res.store.StoreOnchainSummaryRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 门店端统计领域实现
 *
 * <p>门店级查询按 store_id 过滤、不按 user_id 过滤(门店行跨供应商), 访问控制由应用层
 * 门店归属校验承担; 实时表与日表合并后应用层补 0、重排</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreStatDomainImpl implements StoreStatDomain {

    private static final int TREND_DAYS = 30;
    private static final int OVERVIEW_DAYS = 30;
    private static final int REPEAT_ORDER_THRESHOLD = 2;
    private static final int DATAFLOW_DAYS = 30;
    private static final int DYNAMIC_LIMIT = 5;
    private static final int DATA_DOMAIN_COUNT = 6;

    private final BiStatSumDomain statSumDomain;

    private final ChannelDatasetRecordRepository datasetRecordRepository;

    @Override
    public StoreHomeOverviewRes overview(Long storeId) {
        StoreHomeOverviewRes res = new StoreHomeOverviewRes();
        if (storeId == null) {
            log.warn("[BI][store] 经营总览缺少门店ID, fail-closed");
            return res;
        }
        LocalDate today = LocalDate.now();
        LocalDate currentStart = today.minusDays(OVERVIEW_DAYS - 1L);
        LocalDate previousEnd = currentStart.minusDays(1L);
        LocalDate previousStart = previousEnd.minusDays(OVERVIEW_DAYS - 1L);
        res.setCurrent(tradeMetrics(storeId, currentStart, today));
        res.setPrevious(tradeMetrics(storeId, previousStart, previousEnd));
        return res;
    }

    @Override
    public StoreHomeTrendRes trend(Long storeId) {
        StoreHomeTrendRes res = new StoreHomeTrendRes();
        if (storeId == null) {
            log.warn("[BI][store] 交易趋势缺少门店ID, fail-closed");
            return res;
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(TREND_DAYS - 1L);

        QuerySupport query = new QuerySupport();
        query.addField("stat_date");
        query.addField("COUNT(DISTINCT supplier_order_id) AS order_count");
        query.addSumField("pay_amount");
        query.addGroupField("stat_date");
        BizCountMap map = statSumDomain.sumAcrossTables(TradeDO.class,
                storeFilters(storeId, BiEventType.SUPPLIER_TRADE_PAY),
                toDateTime(start), toDateTime(today.atTime(LocalTime.MAX)), query);

        Map<String, TrendPoint> byDate = new HashMap<>();
        if (CollUtil.isNotEmpty(map)) {
            for (Map<String, Object> row : map) {
                String date = toStr(row.get("stat_date"));
                if (date == null) {
                    continue;
                }
                TrendPoint point = new TrendPoint();
                point.setDate(date);
                point.setOrderCount(toInt(row.get("order_count")));
                point.setPayAmount(toMoney(row.get("pay_amount")));
                byDate.put(date, point);
            }
        }
        for (LocalDate day = start; !day.isAfter(today); day = day.plusDays(1)) {
            TrendPoint point = byDate.getOrDefault(day.toString(), new TrendPoint());
            if (point.getDate() == null) {
                point.setDate(day.toString());
            }
            res.getPoints().add(point);
        }
        return res;
    }

    @Override
    public StoreOnchainSummaryRes onchainSummary(Long userId, Long storeId) {
        if (userId == null) {
            log.warn("[BI][store] 上链统计缺少渠道商账号, fail-closed");
            return StoreOnchainSummaryRes.empty();
        }
        ChannelDatasetStatsDTO stats = datasetRecordRepository.stats(userId, storeId);
        StoreOnchainSummaryRes res = new StoreOnchainSummaryRes();
        res.setTradeNodes(stats.getTradeNodes());
        res.setTrustedEvidence(stats.getTrustedEvidence());
        // 核验通过率: 当前版本默认 100
        res.setVerifyPassRate(BigDecimal.valueOf(100));
        return res;
    }

    @Override
    public StoreDataflowRes dataflow(Long userId, Long storeId) {
        StoreDataflowRes res = new StoreDataflowRes();
        if (storeId == null) {
            log.warn("[BI][store] 经营数据流缺少门店ID, fail-closed");
            return res;
        }
        LocalDate today = LocalDate.now();
        LocalDate currentStart = today.minusDays(DATAFLOW_DAYS - 1L);
        LocalDate previousEnd = currentStart.minusDays(1L);
        LocalDate previousStart = previousEnd.minusDays(DATAFLOW_DAYS - 1L);

        // PV/计数类: flow 宽表 SUM(count)
        res.setPageExpose(flowMetric(storeId, BiEventType.STORE_PAGE_EXPOSE, currentStart, today, previousStart, previousEnd));
        res.setPageView(flowMetric(storeId, BiEventType.STORE_PAGE_VIEW, currentStart, today, previousStart, previousEnd));
        res.setGoodsVisit(flowMetric(storeId, BiEventType.STORE_GOODS_VISIT, currentStart, today, previousStart, previousEnd));
        res.setGoodsCollect(flowMetric(storeId, BiEventType.STORE_GOODS_COLLECT, currentStart, today, previousStart, previousEnd));
        res.setOrderPayCount(flowMetric(storeId, BiEventType.STORE_ORDER_PAY, currentStart, today, previousStart, previousEnd));
        res.setDeliverCount(flowMetric(storeId, BiEventType.STORE_FULFILL_DELIVER, currentStart, today, previousStart, previousEnd));
        res.setSignedCount(flowMetric(storeId, BiEventType.STORE_FULFILL_SIGNED, currentStart, today, previousStart, previousEnd));
        res.setSettleCount(flowMetric(storeId, BiEventType.STORE_FULFILL_SETTLE, currentStart, today, previousStart, previousEnd));
        res.setVerifyCount(flowMetric(storeId, BiEventType.STORE_EVIDENCE_VERIFY, currentStart, today, previousStart, previousEnd));

        // UV 类: 合并集合后按 object_id 去重, 不能两张表各自去重相加
        res.setVisitorCount(Metric.of(
                flowUv(storeId, currentStart, today), flowUv(storeId, previousStart, previousEnd)));

        // 上链 2 项: bi_dataset_record 同口径, 本期/上期各取一次
        ChannelDatasetStatsDTO currentOnchain = datasetRecordRepository.statsByRange(userId, storeId,
                currentStart.atStartOfDay(), today.atTime(LocalTime.MAX));
        ChannelDatasetStatsDTO previousOnchain = datasetRecordRepository.statsByRange(userId, storeId,
                previousStart.atStartOfDay(), previousEnd.atTime(LocalTime.MAX));
        res.setTradeNodes(Metric.of(currentOnchain.getTradeNodes(), previousOnchain.getTradeNodes()));
        res.setTrustedEvidence(Metric.of(currentOnchain.getTrustedEvidence(), previousOnchain.getTrustedEvidence()));

        res.setDynamics(latestDynamics(storeId));
        return res;
    }

    // ==================== 私有 ====================

    private TradeMetrics tradeMetrics(Long storeId, LocalDate start, LocalDate end) {
        TradeMetrics metrics = new TradeMetrics();

        QuerySupport payQuery = new QuerySupport();
        payQuery.addSumField("pay_amount");
        payQuery.addField("COUNT(DISTINCT supplier_order_id) AS pay_order_count");
        BizCountMap payMap = statSumDomain.sumAcrossTables(TradeDO.class,
                storeFilters(storeId, BiEventType.SUPPLIER_TRADE_PAY),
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
                storeFilters(storeId, BiEventType.SUPPLIER_TRADE_REFUND),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), refundQuery);
        if (CollUtil.isNotEmpty(refundMap)) {
            Map<String, Object> row = refundMap.getFirst();
            metrics.setRefundAmount(toMoney(row.get("refund_amount")));
            metrics.setRefundOrderCount(toInt(row.get("refund_order_count")));
        }

        metrics.setBuyerCount(uvCount(storeId, start, end));
        metrics.setNewBuyerCount(newBuyerCount(storeId, start, end));
        metrics.setAvgOrderAmount(metrics.getPayAmount().divide(metrics.getPayOrderCount()));
        metrics.setRepurchaseRate(percentage(repeatBuyerCount(storeId, start, end), metrics.getBuyerCount()));
        return metrics;
    }

    /**
     * 区间内按对象全局去重的买家数
     *
     * <p>实时表与日表合并成单一集合后 COUNT(DISTINCT object_id), 不能两张表各自去重后相加</p>
     */
    private int uvCount(Long storeId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT object_id) AS uv_count");
        BizCountMap map = statSumDomain.sumAcrossTables(UvDO.class,
                storeFilters(storeId, BiEventType.SUPPLIER_UV_PAY_BUYER),
                toDateTime(start), toDateTime(end == null ? null : end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0;
        }
        return toInt(map.getFirst().get("uv_count"));
    }

    /**
     * 新客人数: 买家首单日(全历史 MIN(stat_date))落在区间内的买家数
     *
     * <p>按买家分组取 MIN(stat_date), 限定 stat_date 不晚于区间末, 再数首单日落在本区间内的买家</p>
     */
    private int newBuyerCount(Long storeId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("object_id");
        query.addField("MIN(stat_date) AS first_date");
        query.addGroupField("object_id");
        BizCountMap map = statSumDomain.sumAcrossTables(UvDO.class,
                storeFilters(storeId, BiEventType.SUPPLIER_UV_PAY_BUYER),
                null, toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0;
        }
        int count = 0;
        for (Map<String, Object> row : map) {
            String firstDate = toStr(row.get("first_date"));
            // yyyy-MM-dd 字典序与日序一致
            if (firstDate != null && firstDate.compareTo(start.toString()) >= 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * 复购人数: 区间内下单(订单主键去重)达到阈值以上的买家数
     */
    private int repeatBuyerCount(Long storeId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("object_id");
        query.addField("COUNT(DISTINCT fact_id) AS order_cnt");
        query.addGroupField("object_id");
        BizCountMap map = statSumDomain.sumAcrossTables(UvDO.class,
                storeFilters(storeId, BiEventType.SUPPLIER_UV_PAY_BUYER),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0;
        }
        int count = 0;
        for (Map<String, Object> row : map) {
            if (toInt(row.get("order_cnt")) >= REPEAT_ORDER_THRESHOLD) {
                count++;
            }
        }
        return count;
    }

    /**
     * 门店级维度过滤: 只按 store_id + 事件类型, 不按 user_id(门店行跨供应商)
     */
    private Map<String, Object> storeFilters(Long storeId, BiEventType eventType) {
        Map<String, Object> filters = new HashMap<>();
        filters.put("store_id", storeId);
        filters.put("event_type", eventType.name());
        return filters;
    }

    /**
     * 经营数据流本期/上期指标对: flow 宽表按 flowType 维度 SUM(count)
     */
    private Metric flowMetric(Long storeId, BiEventType flowType, LocalDate currentStart, LocalDate currentEnd,
                              LocalDate previousStart, LocalDate previousEnd) {
        return Metric.of(flowSum(storeId, flowType, currentStart, currentEnd),
                flowSum(storeId, flowType, previousStart, previousEnd));
    }

    /**
     * 区间内 flow 宽表计数合计 (实时表 event_time + 日表 biz_date 收边界, SUM(count) 还原 delta)
     */
    private long flowSum(Long storeId, BiEventType flowType, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addSumField("count");
        BizCountMap map = statSumDomain.sumAcrossTables(StoreFlowDO.class,
                flowFilters(storeId, flowType),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0L;
        }
        return toLong(map.getFirst().get("count"));
    }

    /**
     * 区间内访客进入 uv: 实时表与日表合并成单一集合后 COUNT(DISTINCT object_id)
     */
    private long flowUv(Long storeId, LocalDate start, LocalDate end) {
        QuerySupport query = new QuerySupport();
        query.addField("COUNT(DISTINCT object_id) AS uv_count");
        BizCountMap map = statSumDomain.sumAcrossTables(StoreFlowDO.class,
                flowFilters(storeId, BiEventType.STORE_VISITOR),
                toDateTime(start), toDateTime(end.atTime(LocalTime.MAX)), query);
        if (CollUtil.isEmpty(map)) {
            return 0L;
        }
        return toLong(map.getFirst().get("uv_count"));
    }

    /**
     * 轮播最新动态: 实时表与日表 UNION 后按业务时间倒序取前 N 条 flow 事件
     */
    private List<FlowDynamic> latestDynamics(Long storeId) {
        QuerySupport query = new QuerySupport();
        query.addField("flow_type");
        query.addField("event_time");
        query.addField("count");
        query.addDescSortField("event_time");
        query.setLimit(DYNAMIC_LIMIT);
        BizCountMap map = statSumDomain.sumAcrossTables(StoreFlowDO.class, storeOnlyFilters(storeId),
                null, null, query);
        if (CollUtil.isEmpty(map)) {
            return List.of();
        }
        return map.stream()
                .map(this::toFlowDynamic)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 聚合行 → 轮播动态项 (flow_type 落库为枚举 name, 未识别类型跳过不进轮播)
     */
    private FlowDynamic toFlowDynamic(Map<String, Object> row) {
        String typeName = toStr(row.get("flow_type"));
        BiEventType flowType = Arrays.stream(BiEventType.values())
                .filter(type -> type.name().equals(typeName))
                .findFirst()
                .orElse(null);
        if (flowType == null) {
            log.warn("[BI][store] 轮播动态出现未识别的流量类型, 跳过: flowType={}", typeName);
            return null;
        }
        FlowDynamic dynamic = new FlowDynamic();
        dynamic.setFlowType(flowType);
        dynamic.setEventTime(toLocalDateTime(row.get("event_time")));
        dynamic.setCount(toInt(row.get("count")));
        return dynamic;
    }

    /**
     * 数据库时间值 → LocalDateTime (兼容字符串/时间戳两种 JDBC 返回形态)
     */
    private LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime time) {
            return time;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof String text && !text.isBlank()) {
            return LocalDateTime.parse(text.replace(' ', 'T'));
        }
        return null;
    }

    /**
     * flow 宽表维度过滤: store_id + flow_type, 不按 user_id(门店行跨供应商)
     */
    private Map<String, Object> flowFilters(Long storeId, BiEventType flowType) {
        Map<String, Object> filters = storeOnlyFilters(storeId);
        filters.put("flow_type", flowType.name());
        return filters;
    }

    /**
     * flow 宽表维度过滤: 仅 store_id (轮播取全部流量类型)
     */
    private Map<String, Object> storeOnlyFilters(Long storeId) {
        Map<String, Object> filters = new HashMap<>();
        filters.put("store_id", storeId);
        return filters;
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0L;
    }

    private DateTime toDateTime(LocalDate date) {
        return toDateTime(date == null ? null : date.atStartOfDay());
    }

    private DateTime toDateTime(java.time.LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return new DateTime(java.util.Date.from(time.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private BigDecimal percentage(Integer part, Integer total) {
        if (total == null || total <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(part == null ? 0 : part)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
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

    private int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return 0;
    }

    private String toStr(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
