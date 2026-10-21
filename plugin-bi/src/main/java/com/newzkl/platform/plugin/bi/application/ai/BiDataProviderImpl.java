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
import com.newzkl.platform.plugin.bi.application.support.SupplierHomeAssembler;
import com.newzkl.platform.plugin.bi.domain.adapt.api.ChannelWalletApi;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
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

    private final SupplierStatDomain supplierStatDomain;
    private final SupplierHomeAssembler supplierHomeAssembler;
    private final ChannelStatDomain channelStatDomain;
    private final AdminStatDomain adminStatDomain;
    private final BiStatSumDomain statSumDomain;

    /** 渠道商钱包出站端口: 采购金余额/商品席位属当前值指标, 不走宽表 */
    private final ChannelWalletApi channelWalletApi;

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
            case "supplier_home" -> querySupplierHome(accountId);
            case "supplier_todo" -> querySupplierTodo(accountId);
            case "supplier_goods_sales" -> querySupplierGoodsSales(accountId, request);
            case "supplier_settle_trend" -> querySupplierSettleTrend(accountId, request);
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

    // ==================== 供应商查询实现（桥接 SupplierStatDomain）====================

    private List<Map<String, Object>> querySupplierHome(Long accountId) {
        HomeOverviewRes res = supplierHomeAssembler.assemble(accountId);
        return List.of(BeanUtil.beanToMap(res));
    }

    private List<Map<String, Object>> querySupplierTodo(Long accountId) {
        SupplierHomeQuery query = new SupplierHomeQuery();
        query.setUserId(accountId);
        TodoOverviewRes res = supplierStatDomain.todo(query);
        return List.of(BeanUtil.beanToMap(res));
    }

    private List<Map<String, Object>> querySupplierGoodsSales(Long accountId, BiQueryRequest request) {
        SupplierGoodsSalesQuery query = new SupplierGoodsSalesQuery();
        query.setUserId(accountId);
        // 从 request 解析排序和 limit
        // 排序指标取 orderBy.field(元数据指标名), 非 direction; domain 只认 count=销量, 其余=货款金额
        String sortField = request.getOrderBy() == null || request.getOrderBy().isEmpty()
                ? null : request.getOrderBy().get(0).getField();
        query.setSortBy("salesCount".equals(sortField) ? "count" : "supply_amount");
        int limit = 10;
        if (request.getLimit() != null && request.getLimit() > 0) {
            limit = request.getLimit();
        }
        query.setLimit(limit);

        List<GoodsSalesRankItemRes> ranks = supplierStatDomain.goodsSalesRank(query);
        return ranks.stream().map(BeanUtil::beanToMap).toList();
    }

    private List<Map<String, Object>> querySupplierSettleTrend(Long accountId, BiQueryRequest request) {
        SupplierHomeQuery query = new SupplierHomeQuery();
        query.setUserId(accountId);
        // 从 request 解析时间范围
        query.setStartTime(DateUtil.date(request.getDateFrom()));
        query.setEndTime(DateUtil.date(request.getDateTo()));

        List<SettleTrendItemRes> trends = supplierStatDomain.settleTrend(query);
        return trends.stream().map(BeanUtil::beanToMap).toList();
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
                "supplier_home", "SUPPLIER", "供应商首页总览",
                List.of(required("accountId", "LONG", "供应商账号ID（系统自动注入）")),
                List.of(), List.of(),
                List.of(
                        metric("onShelfSkuCount", "INTEGER", "在架SKU数量", "件"),
                        metric("pendingAuditCount", "INTEGER", "待审核商品数", "件"),
                        metric("distributedMarketCount", "INTEGER", "已分发市场数", "个"),
                        metric("coveredChannelCount", "INTEGER", "覆盖渠道数", "个"),
                        metric("monthSupplyOrderCount", "INTEGER", "本月订单数", "单", "当月统计"),
                        metric("monthSettleAmount", "DECIMAL", "本月结算金额", "元", "当月统计")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_todo", "SUPPLIER", "供应商待办事项（当前存量）",
                List.of(required("accountId", "LONG", "供应商账号ID")),
                List.of(), List.of(),
                List.of(
                        metric("waitDeliveryCount", "INTEGER", "等待发货数量", "单"),
                        metric("afterSaleCount", "INTEGER", "售后单数量", "单"),
                        metric("pendingWorkOrderCount", "INTEGER", "待审核工单数量", "单")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_goods_sales", "SUPPLIER", "供应商商品销售数据（按SPU维度）",
                List.of(required("accountId", "LONG", "供应商账号ID")),
                List.of(
                        field("spuId", "LONG", "商品SPU ID", true, false, true, null, null, "分组条件，按商品聚合")
                ),
                List.of(),
                List.of(
                        metric("salesCount", "INTEGER", "销售量", "件"),
                        metric("salesAmount", "DECIMAL", "销售额", "元")
                ),
                List.of(field("eventTime", "DATETIME", "事件时间", true, false, false, "近30天", null, "必传")),
                List.of(
                        derived("客单价", "salesAmount / salesCount", "元", "平均客单价")
                )
        ));

        tables.add(new BiTableMeta(
                "supplier_settle_trend", "SUPPLIER", "供应商供货结算趋势（按月）",
                List.of(required("accountId", "LONG", "供应商账号ID")),
                List.of(field("month", "STRING", "月份（yyyy-MM）", true, false, true, null, null, "分组条件，按月聚合")),
                List.of(),
                List.of(
                        metric("amount", "DECIMAL", "结算金额", "元")
                ),
                List.of(field("eventTime", "DATETIME", "事件时间", true, false, false, "近12个月", null, "必传")),
                List.of()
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
                        metric("contentCount", "INTEGER", "累计生成内容数量", "个")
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
