package com.newzkl.platform.plugin.bi.application.ai;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.newzkl.platform.base.biz.ai.domain.adapt.spi.BiDataProvider;
import com.newzkl.platform.base.biz.ai.model.bi.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta.DerivedMetric;
import com.newzkl.platform.base.biz.ai.model.bi.BiTableMeta.FieldMeta;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierCurrentValueApi;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierWorkbenchStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import com.newzkl.platform.plugin.bi.model.dto.SupplierTodoCountInfo;
import com.newzkl.platform.plugin.bi.model.enums.SupplierOverviewPeriod;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierDailySalesRes.SupplierDailySalesItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierGoodsSalesTopItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchCurrentRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchOverviewRes.TradeMetrics;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierWorkbenchTrendRes.TrendPoint;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BiDataProvider 扩展点实现（plugin-bi 侧，桥接供应商/渠道商/平台统计域与宽表元数据）
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiDataProviderImpl implements BiDataProvider {

    private final ChannelStatDomain channelStatDomain;
    private final AdminStatDomain adminStatDomain;
    private final BiStatSumDomain statSumDomain;

    /** 渠道商钱包出站端口: 采购金余额/商品席位属当前值指标, 不走宽表 */
    private final ChannelWalletApi channelWalletApi;

    /** 供应商工作台统计域: AI 查询桥接工作台总览/当前值/趋势/TOP/每日销售 */
    private final SupplierWorkbenchStatDomain supplierWorkbenchStatDomain;

    /** 供应商当前值端口: AI 待办查询 */
    private final SupplierCurrentValueApi supplierCurrentValueApi;

    // ==================== 元数据（启动时加载，AI 组装查询用）====================

    @Override
    public List<BiTableMeta> getTableMetas(AccountEnum.Identity identity) {
        return switch (identity) {
            case SUPPLIER -> buildSupplierMetas();
            case CHANNEL -> buildChannelMetas();
            case PLATFORM,EMP -> buildAdminMetas();
            case null, default -> List.of();
        };
    }

    // ==================== 数据查询（AI 组装条件后调用）====================

    @Override
    public List<Map<String, Object>> assembleAndQuery(String className, AccountEnum.Identity identity, Long accountId,
                                                      BiQueryRequest request) {
        log.info("BI 查询: className={} identity={} accountId={}", className, identity, accountId);

        return switch (className) {
            case "supplier_home" -> querySupplierHome(accountId, request);
            case "supplier_current" -> querySupplierCurrent(accountId);
            case "supplier_todo" -> querySupplierTodo(accountId);
            case "supplier_goods_sales" -> querySupplierGoodsSales(accountId, request);
            case "supplier_daily_sales" -> querySupplierDailySales(accountId, request);
            case "supplier_settle_trend" -> querySupplierSettleTrend(accountId);
            case "channel_home" -> queryChannelHome(accountId, identity);
            case "channel_week_trend" -> queryChannelWeekTrend(accountId);
            case "channel_month_trend" -> queryChannelMonthTrend(accountId);
            case "admin_home_overview" -> queryAdminHomeOverview();
            case "admin_home_trend" -> queryAdminHomeTrend(request);
            case "admin_month_summary" -> queryAdminMonthSummary();
            case "admin_ai_overview" -> queryAdminAiOverview();
            default -> List.of(Map.of("error", "未知的宽表: " + className));
        };
    }

    // ==================== 供应商查询实现（桥接 SupplierWorkbenchStatDomain + 当前值端口）====================

    private List<Map<String, Object>> querySupplierHome(Long accountId, BiQueryRequest request) {
        SupplierWorkbenchOverviewRes res = supplierWorkbenchStatDomain.overview(accountId, overviewPeriod(request));
        Map<String, Object> row = new LinkedHashMap<>();
        putTradeMetrics(row, "current", res.getCurrentTrade());
        putTradeMetrics(row, "previous", res.getPreviousTrade());
        row.put("currentVisitorCount", res.getCurrentTraffic().getVisitorCount());
        row.put("previousVisitorCount", res.getPreviousTraffic().getVisitorCount());
        return List.of(row);
    }

    private void putTradeMetrics(Map<String, Object> row, String prefix, TradeMetrics metrics) {
        row.put(prefix + "PayAmount", amount(metrics.getPayAmount()));
        row.put(prefix + "PayOrderCount", metrics.getPayOrderCount());
        row.put(prefix + "BuyerCount", metrics.getBuyerCount());
        row.put(prefix + "RefundAmount", amount(metrics.getRefundAmount()));
        row.put(prefix + "RefundOrderCount", metrics.getRefundOrderCount());
        row.put(prefix + "PayConversionRate", metrics.getPayConversionRate());
    }

    private List<Map<String, Object>> querySupplierCurrent(Long accountId) {
        SupplierWorkbenchCurrentRes res = supplierWorkbenchStatDomain.currentMetrics(accountId);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("onShelfSkuCount", res.getOnShelfSkuCount());
        row.put("pendingAuditSkuCount", res.getPendingAuditSkuCount());
        row.put("distributedMarketCount", res.getDistributedMarketCount());
        row.put("coveredChannelCount", res.getCoveredChannelCount());
        row.put("depositAmount", amount(res.getDepositAmount()));
        row.put("seatUsed", res.getSeatUsed());
        row.put("seatTotal", res.getSeatTotal());
        return List.of(row);
    }

    private List<Map<String, Object>> querySupplierTodo(Long accountId) {
        SupplierTodoCountInfo info = supplierCurrentValueApi.todo(accountId);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("operationTodoCount", info.getOperationTodoCount());
        row.put("pendingViolationCount", info.getPendingViolationCount());
        row.put("waitDeliveryCount", info.getWaitDeliveryCount());
        row.put("nearTimeoutCount", info.getNearTimeoutCount());
        row.put("pendingAfterSaleCount", info.getPendingAfterSaleCount());
        row.put("lowStockCount", info.getLowStockCount());
        row.put("soldOutCount", info.getSoldOutCount());
        return List.of(row);
    }

    private List<Map<String, Object>> querySupplierGoodsSales(Long accountId, BiQueryRequest request) {
        int days = "LAST_30_DAYS".equalsIgnoreCase(conditionValue(request, "period")) ? 30 : 7;
        List<SupplierGoodsSalesTopItemRes> items = supplierWorkbenchStatDomain.goodsSalesTop(accountId, days);
        List<Map<String, Object>> rows = new ArrayList<>(items.size());
        for (SupplierGoodsSalesTopItemRes item : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("spuId", item.getSpuId());
            row.put("spuName", item.getSpuName());
            // AI 表沿用旧字段名 salesCount, 数据源为商品销售宽表的销量
            row.put("salesCount", item.getSalesQty());
            row.put("orderCount", item.getOrderCount());
            row.put("salesAmount", amount(item.getSalesAmount()));
            row.put("ratio", item.getRatio());
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> querySupplierDailySales(Long accountId, BiQueryRequest request) {
        int days = "30".equals(conditionValue(request, "days")) ? 30 : 7;
        SupplierDailySalesRes res = supplierWorkbenchStatDomain.dailySales(accountId, days, 1, 30);
        List<Map<String, Object>> rows = new ArrayList<>(res.getList().size());
        for (SupplierDailySalesItemRes item : res.getList()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", item.getDate());
            row.put("salesQty", item.getSalesQty());
            row.put("salesAmount", amount(item.getSalesAmount()));
            row.put("avgOrderAmount", amount(item.getAvgOrderAmount()));
            row.put("orderCount", item.getOrderCount());
            row.put("spuCount", item.getSpuCount());
            row.put("brandCount", item.getBrandCount());
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> querySupplierSettleTrend(Long accountId) {
        SupplierWorkbenchTrendRes res = supplierWorkbenchStatDomain.trend(accountId);
        Map<String, Integer> orderCountByDate = new HashMap<>();
        for (TrendPoint point : res.getSupplyOrder().getCurrentMonth()) {
            orderCountByDate.put(point.getDate(), point.getCount() == null ? 0 : point.getCount());
        }
        List<Map<String, Object>> rows = new ArrayList<>(res.getSettlement().getCurrentMonth().size());
        for (TrendPoint point : res.getSettlement().getCurrentMonth()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", point.getDate());
            row.put("settlementAmount", amount(point.getAmount()));
            row.put("supplyOrderCount", orderCountByDate.getOrDefault(point.getDate(), 0));
            rows.add(row);
        }
        return rows;
    }

    /**
     * 总览周期: 读查询条件 period, 缺省今日
     */
    private SupplierOverviewPeriod overviewPeriod(BiQueryRequest request) {
        String value = conditionValue(request, "period");
        if (value != null) {
            for (SupplierOverviewPeriod period : SupplierOverviewPeriod.values()) {
                if (period.name().equalsIgnoreCase(value)) {
                    return period;
                }
            }
        }
        return SupplierOverviewPeriod.TODAY;
    }

    /**
     * 读取查询条件中指定字段的值
     */
    private String conditionValue(BiQueryRequest request, String field) {
        if (request == null || request.getConditions() == null) {
            return null;
        }
        for (BiQueryRequest.Condition condition : request.getConditions()) {
            if (field.equals(condition.getField()) && condition.getValue() != null) {
                return String.valueOf(condition.getValue());
            }
        }
        return null;
    }

    // ==================== 渠道商查询实现（桥接 ChannelStatDomain + 钱包出站端口）====================

    private List<Map<String, Object>> queryChannelHome(Long accountId, AccountEnum.Identity identity) {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(accountId);
        com.newzkl.platform.plugin.bi.model.res.channel.HomeOverviewRes res = channelStatDomain.home(query);

        // 采购金余额/商品席位属钱包当前值, 经出站端口实时取
        ChannelWalletInfo wallet = channelWalletApi.queryWallet(accountId, identity);
        if (wallet != null) {
            res.setPurchaseBalance(wallet.getPurchaseBalance());
            res.setSeatTotal(wallet.getSeatTotal());
        }
        return List.of(BeanUtil.beanToMap(res));
    }

    private List<Map<String, Object>> queryChannelWeekTrend(Long accountId) {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(accountId);

        List<TradeTrendItemRes> trends = channelStatDomain.weekTrend(query);
        return trends.stream().map(BeanUtil::beanToMap).toList();
    }

    private List<Map<String, Object>> queryChannelMonthTrend(Long accountId) {
        ChannelHomeQuery query = new ChannelHomeQuery();
        query.setUserId(accountId);

        List<TradeTrendItemRes> trends = channelStatDomain.monthTrend(query);
        return trends.stream().map(BeanUtil::beanToMap).toList();
    }

    // ==================== 平台查询实现（桥接 AdminStatDomain）====================

    private List<Map<String, Object>> queryAdminHomeOverview() {
        AdminHomeOverviewQuery query = new AdminHomeOverviewQuery();
        query.setStartTime(DateUtil.beginOfDay(DateUtil.date()));
        com.newzkl.platform.plugin.bi.model.res.admin.HomeOverviewRes res = adminStatDomain.homeOverview(query);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("todayGmv", amount(res.getTodayGmv()));
        row.put("yesterdayGmv", amount(res.getYesterdayGmv()));
        row.put("todayPayAmount", amount(res.getTodayPayAmount()));
        row.put("yesterdayPayAmount", amount(res.getYesterdayPayAmount()));
        row.put("todayPayOrderCount", res.getTodayPayOrderCount());
        row.put("yesterdayPayOrderCount", res.getYesterdayPayOrderCount());
        row.put("todayOrderCount", res.getTodayOrderCount());
        row.put("yesterdayOrderCount", res.getYesterdayOrderCount());
        row.put("todayMemberCount", res.getTodayMemberCount());
        row.put("yesterdayMemberCount", res.getYesterdayMemberCount());
        row.put("todayEvidenceCount", res.getTodayEvidenceCount());
        row.put("yesterdayEvidenceCount", res.getYesterdayEvidenceCount());
        row.put("todayNewGoodsCount", res.getTodayNewGoodsCount());
        row.put("yesterdayNewGoodsCount", res.getYesterdayNewGoodsCount());
        return List.of(row);
    }

    private List<Map<String, Object>> queryAdminHomeTrend(BiQueryRequest request) {
        AdminHomeTradeQuery query = new AdminHomeTradeQuery();
        // 未指定区间时默认近7日(含今天)
        query.setStartTime(request.getDateFrom() != null ? toDateTime(request.getDateFrom())
                : DateUtil.beginOfDay(DateUtil.offsetDay(DateUtil.date(), -6)));
        query.setEndTime(request.getDateTo() != null ? toDateTime(request.getDateTo()) : DateUtil.date());

        List<HomeTrendItemRes> trends = adminStatDomain.homeTrend(query);
        return trends.stream().map(BeanUtil::beanToMap).toList();
    }

    private List<Map<String, Object>> queryAdminMonthSummary() {
        MonthSummaryRes res = adminStatDomain.monthSummary(new AdminMonthSummaryQuery());

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("monthGmv", amount(res.getMonthGmv()));
        row.put("monthOrderCount", res.getMonthOrderCount());
        row.put("monthRefundAmount", amount(res.getMonthRefundAmount()));
        row.put("monthMemberCount", res.getMonthMemberCount());
        row.put("monthNewEnterCount", res.getMonthNewEnterCount());
        return List.of(row);
    }

    private List<Map<String, Object>> queryAdminAiOverview() {
        AiOverviewRes res = adminStatDomain.aiOverview(new AiOverviewQuery());

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("agentCount", res.getAgentCount());
        row.put("callCount", res.getCallCount());
        row.put("contentCount", res.getContentCount());
        return List.of(row);
    }

    // ==================== 供应商宽表元数据 ====================

    private List<BiTableMeta> buildSupplierMetas() {
        List<BiTableMeta> tables = new ArrayList<>();

        tables.add(new BiTableMeta(
                "supplier_home", "SUPPLIER", "供应商工作台经营总览（本周期与上周期对照，周期缺省今日）",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(),
                List.of(field("period", "STRING", "统计周期", false, false, false, "TODAY", null,
                        "可选 TODAY/LAST_3_DAYS/LAST_7_DAYS/LAST_30_DAYS，缺省 TODAY；上周期为紧邻前面等长区间")),
                List.of(
                        metric("currentPayAmount", "DECIMAL", "本周期成交金额", "元"),
                        metric("currentPayOrderCount", "INTEGER", "本周期成交订单数", "单"),
                        metric("currentBuyerCount", "INTEGER", "本周期成交人数", "人"),
                        metric("currentRefundAmount", "DECIMAL", "本周期退款金额", "元"),
                        metric("currentRefundOrderCount", "INTEGER", "本周期退款订单量", "单"),
                        metric("currentPayConversionRate", "DECIMAL", "本周期支付转化率", "%", "成交人数/商品访客数×100"),
                        metric("currentVisitorCount", "INTEGER", "本周期商品总访客数", "人"),
                        metric("previousPayAmount", "DECIMAL", "上周期成交金额", "元"),
                        metric("previousPayOrderCount", "INTEGER", "上周期成交订单数", "单"),
                        metric("previousBuyerCount", "INTEGER", "上周期成交人数", "人"),
                        metric("previousRefundAmount", "DECIMAL", "上周期退款金额", "元"),
                        metric("previousRefundOrderCount", "INTEGER", "上周期退款订单量", "单"),
                        metric("previousPayConversionRate", "DECIMAL", "上周期支付转化率", "%", "成交人数/商品访客数×100"),
                        metric("previousVisitorCount", "INTEGER", "上周期商品总访客数", "人")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_current", "SUPPLIER", "供应商工作台当前值（实时存量）",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(), List.of(),
                List.of(
                        metric("onShelfSkuCount", "INTEGER", "在架供货 SKU 数", "件"),
                        metric("pendingAuditSkuCount", "INTEGER", "待审核 SKU 数", "件"),
                        metric("distributedMarketCount", "INTEGER", "已分发市场数", "个"),
                        metric("coveredChannelCount", "INTEGER", "覆盖渠道数", "个"),
                        metric("depositAmount", "DECIMAL", "保证金余额", "元"),
                        metric("seatUsed", "INTEGER", "商品席位已用", "席"),
                        metric("seatTotal", "INTEGER", "商品席位总数", "席")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_todo", "SUPPLIER", "供应商工作台待办（实时存量）",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(), List.of(),
                List.of(
                        metric("operationTodoCount", "INTEGER", "经营待办数", "项"),
                        metric("pendingViolationCount", "INTEGER", "待处理违规数", "项"),
                        metric("waitDeliveryCount", "INTEGER", "待发货订单数", "单"),
                        metric("nearTimeoutCount", "INTEGER", "即将超时订单数", "单"),
                        metric("pendingAfterSaleCount", "INTEGER", "待处理售后数", "单"),
                        metric("lowStockCount", "INTEGER", "库存紧张商品数", "个"),
                        metric("soldOutCount", "INTEGER", "商品售罄数", "个")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_goods_sales", "SUPPLIER", "供应商商品销量 TOP5（按商品，周期缺省近7天）",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(
                        field("spuId", "LONG", "商品 SPU ID", false, false, true, null, null, "按商品维度展示"),
                        field("spuName", "STRING", "商品名称", false, false, true, null, null, "商品维度展示")
                ),
                List.of(field("period", "STRING", "统计周期", false, false, false, "LAST_7_DAYS", null,
                        "可选 LAST_7_DAYS/LAST_30_DAYS，缺省 LAST_7_DAYS")),
                List.of(
                        metric("salesCount", "DECIMAL", "销量", "件"),
                        metric("orderCount", "INTEGER", "订单数", "单"),
                        metric("salesAmount", "DECIMAL", "销售额", "元"),
                        metric("ratio", "DECIMAL", "销量占比", "%")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_daily_sales", "SUPPLIER", "供应商每日销售数据（按日，天数缺省7天）",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(field("date", "STRING", "日期（yyyy-MM-dd）", false, false, true, null, null, "逐日展示的维度")),
                List.of(field("days", "INTEGER", "统计天数", false, false, false, "7", "天",
                        "可选 7 或 30，缺省 7")),
                List.of(
                        metric("salesQty", "DECIMAL", "销量", "件"),
                        metric("salesAmount", "DECIMAL", "销售额", "元"),
                        metric("avgOrderAmount", "DECIMAL", "客单价", "元", "销售额/订单数，订单数为 0 时为空"),
                        metric("orderCount", "INTEGER", "订单数", "单"),
                        metric("spuCount", "INTEGER", "商品数", "个"),
                        metric("brandCount", "INTEGER", "品牌数", "个")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_settle_trend", "SUPPLIER", "供应商本月结算金额与供货订单逐日趋势",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(field("date", "STRING", "日期（yyyy-MM-dd）", false, false, true, null, null, "逐日展示的维度")),
                List.of(),
                List.of(
                        metric("settlementAmount", "DECIMAL", "结算金额", "元"),
                        metric("supplyOrderCount", "INTEGER", "供货订单数", "单")
                ),
                List.of(), List.of()
        ));

        return tables;
    }

    // ==================== 渠道商宽表元数据 ====================

    private List<BiTableMeta> buildChannelMetas() {
        List<BiTableMeta> tables = new ArrayList<>();

        tables.add(new BiTableMeta(
                "channel_home", "CHANNEL", "渠道商首页总览（累计值 + 今日/昨日对照）",
                List.of(required("accountId", "LONG", "渠道商账号ID（系统自动注入）")),
                List.of(), List.of(),
                List.of(
                        metric("totalOrderAmount", "DECIMAL", "总订单金额", "元"),
                        metric("totalOrderCount", "INTEGER", "总订单数", "单"),
                        metric("purchaseBalance", "DECIMAL", "采购金余额", "元", "钱包当前值, 实时取"),
                        metric("seatTotal", "INTEGER", "商品席位", "席", "钱包当前值, 实时取"),
                        metric("todayIncome", "DECIMAL", "今日收益", "元", "今日实时"),
                        metric("yesterdayIncome", "DECIMAL", "昨日收益", "元", "昨日整天"),
                        metric("todayPayAmount", "DECIMAL", "今日支付金额", "元", "今日实时"),
                        metric("yesterdayPayAmount", "DECIMAL", "昨日支付金额", "元", "昨日整天"),
                        metric("todayOrderCount", "INTEGER", "今日订单数", "单", "今日实时"),
                        metric("yesterdayOrderCount", "INTEGER", "昨日订单数", "单", "昨日整天")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "channel_week_trend", "CHANNEL", "渠道商本周交易走势（周一至周日逐日）",
                List.of(required("accountId", "LONG", "渠道商账号ID（系统自动注入）")),
                List.of(field("label", "STRING", "趋势日（周一~周日）", false, false, true, null, null, "逐日展示的维度")),
                List.of(),
                List.of(
                        metric("salesAmount", "DECIMAL", "销售额", "元"),
                        metric("orderCount", "INTEGER", "订单数", "单")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "channel_month_trend", "CHANNEL", "渠道商本月交易走势（1日至月末逐日）",
                List.of(required("accountId", "LONG", "渠道商账号ID（系统自动注入）")),
                List.of(field("label", "STRING", "趋势日（1日~N日）", false, false, true, null, null, "逐日展示的维度")),
                List.of(),
                List.of(
                        metric("salesAmount", "DECIMAL", "销售额", "元"),
                        metric("orderCount", "INTEGER", "订单数", "单")
                ),
                List.of(), List.of()
        ));

        return tables;
    }

    // ==================== 平台宽表元数据 ====================

    private List<BiTableMeta> buildAdminMetas() {
        List<BiTableMeta> tables = new ArrayList<>();

        tables.add(new BiTableMeta(
                "admin_home_overview", "PLATFORM", "平台首页实时概况（今日与昨日对照）",
                List.of(),
                List.of(), List.of(),
                List.of(
                        metric("todayGmv", "DECIMAL", "今日交易额", "元"),
                        metric("yesterdayGmv", "DECIMAL", "昨日交易额", "元"),
                        metric("todayPayAmount", "DECIMAL", "今日支付金额", "元"),
                        metric("yesterdayPayAmount", "DECIMAL", "昨日支付金额", "元"),
                        metric("todayPayOrderCount", "INTEGER", "今日支付订单", "笔"),
                        metric("yesterdayPayOrderCount", "INTEGER", "昨日支付订单", "笔"),
                        metric("todayOrderCount", "INTEGER", "今日订单数", "笔", "下单即计, 非已支付"),
                        metric("yesterdayOrderCount", "INTEGER", "昨日订单数", "笔"),
                        metric("todayMemberCount", "INTEGER", "今日新增会员", "人"),
                        metric("yesterdayMemberCount", "INTEGER", "昨日新增会员", "人"),
                        metric("todayEvidenceCount", "INTEGER", "今日上链存证", "条"),
                        metric("yesterdayEvidenceCount", "INTEGER", "昨日上链存证", "条"),
                        metric("todayNewGoodsCount", "INTEGER", "今日新增商品", "个"),
                        metric("yesterdayNewGoodsCount", "INTEGER", "昨日新增商品", "个")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "admin_home_trend", "PLATFORM", "平台近7日交易额与上链量趋势（逐日）",
                List.of(),
                List.of(field("date", "STRING", "日期（MM-dd）", false, false, true, null, null, "逐日展示的维度")),
                List.of(),
                List.of(
                        metric("gmv", "DECIMAL", "交易额", "元"),
                        metric("onChainCount", "INTEGER", "上链量", "条")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "admin_month_summary", "PLATFORM", "平台本月累计（月初至今）",
                List.of(),
                List.of(), List.of(),
                List.of(
                        metric("monthGmv", "DECIMAL", "本月交易额", "元"),
                        metric("monthOrderCount", "INTEGER", "本月订单数", "笔"),
                        metric("monthRefundAmount", "DECIMAL", "本月退款金额", "元"),
                        metric("monthMemberCount", "INTEGER", "本月新增会员", "人"),
                        metric("monthNewEnterCount", "INTEGER", "本月新入驻", "户")
                ),
                List.of(),
                List.of()
        ));

        tables.add(new BiTableMeta(
                "admin_ai_overview", "PLATFORM", "AI 智能中心概览（累计）",
                List.of(),
                List.of(), List.of(),
                List.of(
                        metric("agentCount", "INTEGER", "智能体数量", "个", "运行中的生图/生视频模型数, 实时取"),
                        metric("callCount", "INTEGER", "累计调用次数", "次"),
                        metric("contentCount", "INTEGER", "累计成功生成内容数量", "个", "生图按张数/生视频按条数累计, 标题不计入")
                ),
                List.of(), List.of()
        ));

        return tables;
    }

    // ==================== 工具方法 ====================

    /** Money → 元金额, 未设置返回 null */
    private static BigDecimal amount(Money money) {
        return money == null || money.isNull() ? null : money.getAmount();
    }

    /** LocalDateTime → hutool DateTime（经 Date 桥接, 兼容任意 hutool 版本） */
    private static DateTime toDateTime(LocalDateTime localDateTime) {
        return DateTime.of(Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private static FieldMeta required(String name, String type, String desc) {
        return new FieldMeta(name, type, desc, true, false, false, null, null, null);
    }

    private static FieldMeta metric(String name, String type, String desc, String unit) {
        return new FieldMeta(name, type, desc, false, true, false, null, unit, null);
    }

    private static FieldMeta metric(String name, String type, String desc, String unit, String aiHint) {
        return new FieldMeta(name, type, desc, false, true, false, null, unit, aiHint);
    }

    private static FieldMeta field(String name, String type, String desc, boolean required, boolean aggregable, boolean groupable, String defaultValue, String unit, String aiHint) {
        return new FieldMeta(name, type, desc, required, aggregable, groupable, defaultValue, unit, aiHint);
    }

    private static DerivedMetric derived(String name, String formula, String unit, String aiHint) {
        return new DerivedMetric(name, formula, unit, aiHint);
    }
}
