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
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.ChannelStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.ChannelWalletInfo;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeOverviewQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminHomeTradeQuery;
import com.newzkl.platform.plugin.bi.model.query.AdminMonthSummaryQuery;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.query.ChannelHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.HomeTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MonthSummaryRes;
import com.newzkl.platform.plugin.bi.model.res.channel.TradeTrendItemRes;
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
        // 供应商工作台已迁移到 /bi/supplier/workbench，AI 供应商宽表元数据随旧供应商 BI 一并下线
        return List.of();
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
