package com.newzkl.platform.plugin.bi.application.ai;

import com.newzkl.platform.base.biz.ai.domain.bi.BiDataProvider;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiQueryRequest;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiTableMeta;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiTableMeta.DerivedMetric;
import com.newzkl.platform.base.biz.ai.domain.bi.meta.BiTableMeta.FieldMeta;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierGoodsSalesDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierSettleTrendDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierTodoDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.query.SupplierGoodsSalesQuery;
import com.newzkl.platform.plugin.bi.model.query.SupplierHomeQuery;
import com.newzkl.platform.plugin.bi.model.res.supplier.GoodsSalesRankItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.HomeOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.SettleTrendItemRes;
import com.newzkl.platform.plugin.bi.model.res.supplier.TodoOverviewRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * BiDataProvider 实现（plugin-bi 侧，桥接 SupplierStatDomain + 宽表元数据）
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BiDataProviderImpl implements BiDataProvider {

    private final SupplierStatDomain supplierStatDomain;
    private final BiStatSumDomain statSumDomain;

    // ==================== 元数据（启动时加载，AI 组装查询用）====================

    @Override
    public List<BiTableMeta> getTableMetas(String identity) {
        return switch (identity != null ? identity : "") {
            case "SUPPLIER" -> buildSupplierMetas();
            // TODO: case "CHANNEL" -> buildChannelMetas();
            // TODO: case "PLATFORM" -> buildAdminMetas();
            default -> List.of();
        };
    }

    // ==================== 数据查询（AI 组装条件后调用）====================

    @Override
    public List<Map<String, Object>> assembleAndQuery(String className, String identity, Long accountId, BiQueryRequest request) {
        log.info("BI 查询: className={} identity={} accountId={}", className, identity, accountId);

        return switch (className) {
            case "supplier_home" -> querySupplierHome(accountId);
            case "supplier_todo" -> querySupplierTodo(accountId);
            case "supplier_goods_sales" -> querySupplierGoodsSales(accountId, request);
            case "supplier_settle_trend" -> querySupplierSettleTrend(accountId, request);
            default -> List.of(Map.of("error", "未知的宽表: " + className));
        };
    }

    // ==================== 供应商查询实现（桥接 SupplierStatDomain）====================

    private List<Map<String, Object>> querySupplierHome(Long accountId) {
        SupplierHomeQuery query = new SupplierHomeQuery();
        query.setUserId(accountId);
        HomeOverviewRes res = supplierStatDomain.home(query);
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
        String sortBy = "amount";
        int limit = 10;
        if (request.orderBy() != null && !request.orderBy().isEmpty()) {
            sortBy = request.orderBy().get(0).direction();
        }
        if (request.limit() != null && request.limit() > 0) {
            limit = request.limit();
        }
        query.setSortBy(sortBy);
        query.setLimit(limit);

        List<GoodsSalesRankItemRes> ranks = supplierStatDomain.goodsSalesRank(query);
        return ranks.stream().map(BeanUtil::beanToMap).toList();
    }

    private List<Map<String, Object>> querySupplierSettleTrend(Long accountId, BiQueryRequest request) {
        SupplierHomeQuery query = new SupplierHomeQuery();
        query.setUserId(accountId);
        // 从 request 解析时间范围
        if (request.dateFrom() != null) {
            query.setStartTime(LocalDate.parse(request.dateFrom(), DateTimeFormatter.ISO_DATE));
        }
        if (request.dateTo() != null) {
            query.setEndTime(LocalDate.parse(request.dateTo(), DateTimeFormatter.ISO_DATE));
        }

        List<SettleTrendItemRes> trends = supplierStatDomain.settleTrend(query);
        return trends.stream().map(BeanUtil::beanToMap).toList();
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
                        metric("marketCount", "INTEGER", "已分发市场数", "个"),
                        metric("channelCount", "INTEGER", "覆盖渠道数", "个"),
                        metric("monthOrderCount", "INTEGER", "本月订单数", "单", "当月统计"),
                        metric("monthSettleAmount", "DECIMAL", "本月结算金额", "元", "当月统计"),
                        metric("payRate", "DECIMAL", "回款及时率", "%")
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
                        metric("stockWarnCount", "INTEGER", "库存紧张数量", "件"),
                        metric("soldOutCount", "INTEGER", "商品售罄数量", "件"),
                        metric("pendingWorkOrderCount", "INTEGER", "待审核工单数量", "单")
                ),
                List.of(), List.of()
        ));

        tables.add(new BiTableMeta(
                "supplier_goods_sales", "SUPPLIER", "供应商商品销售数据（按SPU维度）",
                List.of(required("accountId", "LONG", "供应商账号ID")),
                List.of(
                        field("spuId", "LONG", "商品SPU ID", true, false, true, null, null, "分组条件，按商品聚合"),
                        field("spuName", "STRING", "商品名称", false, false, true, null, null, "展示用")
                ),
                List.of(),
                List.of(
                        metric("salesCount", "INTEGER", "销售量", "件"),
                        metric("salesAmount", "DECIMAL", "销售额", "元")
                ),
                List.of(field("eventTime", "DATETIME", "事件时间", true, false, false, "近30天", null, "必传")),
                List.of(
                        derived("退款率", "refundCount / salesCount * 100", "%", "退货率/退款率"),
                        derived("客单价", "salesAmount / salesCount", "元", "平均客单价")
                )
        ));

        tables.add(new BiTableMeta(
                "supplier_settle_trend", "SUPPLIER", "供应商供货结算趋势（按月）",
                List.of(required("accountId", "LONG", "供应商账号ID")),
                List.of(field("month", "STRING", "月份（yyyy-MM）", true, false, true, null, null, "分组条件，按月聚合")),
                List.of(),
                List.of(
                        metric("settleAmount", "DECIMAL", "结算金额", "元"),
                        metric("orderCount", "INTEGER", "订单数", "单")
                ),
                List.of(field("eventTime", "DATETIME", "事件时间", true, false, false, "近12个月", null, "必传")),
                List.of(derived("平均单笔结算", "settleAmount / orderCount", "元", "平均每单结算金额"))
        ));

        return tables;
    }

    // ==================== 工具方法 ====================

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